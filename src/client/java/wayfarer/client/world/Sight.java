package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.List;

/**
 * What the player sees of a block from where they stand.
 *
 * @param aim     a point on the block that the crosshair can meet and the hand can reach, or null
 * @param blocker the block in front of it when no point can be seen; otherwise null
 */
public record Sight(Vec3 aim, BlockPos blocker) {
	/**
	 * Design choice: how far from the middle of a block to look for a visible point, as a part of its size, to each side.
	 * Cost: a block of which only a thinner strip shows at an edge counts as hidden.
	 */
	private static final double ASIDE = 0.375;
	private static final Vec3[] POINTS = {Vec3.ZERO, new Vec3(0, -ASIDE, 0), new Vec3(0, ASIDE, 0), new Vec3(0, 0, -ASIDE),
		new Vec3(0, 0, ASIDE), new Vec3(-ASIDE, 0, 0), new Vec3(ASIDE, 0, 0)};

	/**
	 * Design choice: which part of its size a point on a side is off the middle at least. Right in the middle, a rounding error
	 * decides on which half of the side the click is, and with that for example on which side a door has its hinge. Differs by axis,
	 * because right between two directions the same happens to the way that a block faces. Cost: none, a player cannot see it.
	 */
	private static final Vec3 OFF = new Vec3(-0.02, -0.02, -0.03);
	/**
	 * The points of a side, low ones first. Vanilla: a slab placed against the upper half of a side gets into the upper half of
	 * its block ({@code SlabBlock.getStateForPlacement}), but on a floor it belongs into the lower.
	 */
	private static final Vec3[] LOW_POINTS = {OFF.with(Direction.Axis.Y, -ASIDE), OFF, OFF.with(Direction.Axis.Z, -ASIDE),
		OFF.with(Direction.Axis.Z, ASIDE), OFF.with(Direction.Axis.X, -ASIDE), OFF.with(Direction.Axis.X, ASIDE), OFF.with(Direction.Axis.Y, ASIDE)};

	/** What the player sees of the block as they stand now. */
	public static Sight of(LocalPlayer player, BlockPos pos) {
		return of(player, player.getEyePosition(), pos);
	}

	/**
	 * What the player sees of the block with the eyes at {@code eye}.
	 * Looks at the middle of the block first, then at points to its sides. Each look goes on to the far side of the block,
	 * because one such as a vine on two walls is empty in the middle.
	 * Does not look at all when the block is too far away: a look goes from block to block, and one over millions of them would hold
	 * up the game for seconds.
	 */
	public static Sight of(LocalPlayer player, Vec3 eye, BlockPos pos) {
		if (!inReach(player, pos)) return new Sight(null, null);
		BlockGetter level = player.level();
		VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
		AABB box = shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos);
		double across = new Vec3(box.getXsize(), box.getYsize(), box.getZsize()).length();
		BlockPos blocker = null;
		boolean seen = false;
		for (Vec3 point : POINTS) {
			Vec3 to = box.getCenter().add(point.multiply(box.getXsize(), box.getYsize(), box.getZsize()));
			BlockHitResult hit = look(player, eye, to, across);
			boolean met = hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos);
			if (met && hit.getLocation().closerThan(eye, player.blockInteractionRange())) return new Sight(hit.getLocation(), null);
			if (met || hit.getType() == HitResult.Type.MISS || eye.distanceToSqr(hit.getLocation()) > eye.distanceToSqr(to)) {
				seen = true;
			} else if (blocker == null) {
				blocker = hit.getBlockPos();
			}
		}
		return new Sight(null, seen ? null : blocker);
	}

	/** The points on one side of a block that the crosshair can meet and the hand can reach with the eyes at {@code eye}. */
	public static List<BlockHitResult> side(LocalPlayer player, Vec3 eye, BlockPos pos, Direction side) {
		List<BlockHitResult> hits = new ArrayList<>();
		VoxelShape shape = player.level().getBlockState(pos).getShape(player.level(), pos);
		if (shape.isEmpty()) return hits;
		AABB box = shape.bounds().move(pos);
		Direction.Axis axis = side.getAxis();
		double plane = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(axis) : box.min(axis);
		boolean facesAway = (eye.get(axis) - plane) * side.getAxisDirection().getStep() <= 0;
		if (facesAway) return hits;
		for (Vec3 point : LOW_POINTS) {
			Vec3 to = box.getCenter().add(point.multiply(box.getXsize(), box.getYsize(), box.getZsize())).with(axis, plane);
			BlockHitResult hit = look(player, eye, to, box.getSize());
			if (hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos) && hit.getDirection() == side
				&& hit.getLocation().closerThan(eye, player.blockInteractionRange())) hits.add(hit);
		}
		return hits;
	}

	/** What the crosshair meets when the player looks at {@code to} and {@code beyond} it. */
	private static BlockHitResult look(LocalPlayer player, Vec3 eye, Vec3 to, double beyond) {
		Vec3 end = to.add(to.subtract(eye).normalize().scale(beyond));
		return player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
	}

	/** Why the player cannot get at the block at {@code pos} that this is the sight of: too far away, or something is in front. */
	public ToolResult obstacle(LocalPlayer player, BlockPos pos) {
		if (!inReach(player, pos)) return tooFar(player, pos);
		if (blocker == null) return null;
		return ToolResult.error(ErrorCode.CANNOT_REACH, BlockSurroundings.name(player.level(), blocker) + " is in front of "
			+ BlockSurroundings.text(pos), "break that first, or go where you can see the block");
	}

	/**
	 * Why the player cannot click so that something comes to {@code pos}, or null. What they cannot see comes first, so that no answer
	 * tells what is hidden behind other blocks.
	 *
	 * @param spot whether there is something that they can click on for it
	 */
	public static ToolResult hidden(LocalPlayer player, Vec3 eye, BlockPos pos, boolean spot) {
		Sight sight = of(player, eye, pos);
		ToolResult obstacle = sight.obstacle(player, pos);
		if (obstacle != null) return obstacle;
		if (BlockSurroundings.nothing(player.level(), pos)) return spot ? null : noSide(pos);
		return sight.aim() == null ? tooFar(player, pos) : null;
	}

	/** The answer when the player sees nothing to click on so that something comes to {@code pos}. */
	private static ToolResult noSide(BlockPos pos) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "you see no side of a block beside " + BlockSurroundings.text(pos)
			+ " to place it against", "go beside it, where there is room above it, or place a block beside it first");
	}

	/**
	 * Whether the hand can reach some part of the place. Like vanilla's {@code Player.isWithinBlockInteractionRange}, whose box of the
	 * last block that an {@code int} can name wraps around, though, and then has the player in it.
	 */
	private static boolean inReach(LocalPlayer player, BlockPos pos) {
		AABB place = AABB.unitCubeFromLowerCorner(Vec3.atLowerCornerOf(pos));
		return place.distanceToSqr(player.getEyePosition()) < Mth.square(player.blockInteractionRange());
	}

	public static ToolResult tooFar(LocalPlayer player, BlockPos pos) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, BlockSurroundings.text(pos) + " is too far away; you reach "
			+ player.blockInteractionRange() + " blocks from your eyes");
	}
}
