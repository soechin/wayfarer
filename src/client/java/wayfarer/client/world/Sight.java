package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.NextStep;
import wayfarer.core.result.ToolResult;
import wayfarer.core.building.Clicks;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What the player sees of a block from where they stand.
 *
 * @param aim     a point on the block that the crosshair can meet and the hand can reach, or null
 * @param blocker the block in front of it when no point can be seen; otherwise null
 */
public record Sight(Vec3 aim, BlockPos blocker) {
	/** How far from the middle of a block to look for a visible point, as a part of its size, to each side. */
	public static final double ASIDE = Clicks.ASIDE;
	static final List<Vec3> POINTS = List.of(Vec3.ZERO, new Vec3(0, -ASIDE, 0), new Vec3(0, ASIDE, 0), new Vec3(0, 0, -ASIDE),
		new Vec3(0, 0, ASIDE), new Vec3(-ASIDE, 0, 0), new Vec3(ASIDE, 0, 0));
	/**
	 * The same for a source of water or lava, whose surface is what shows of it as a rule: in a hole in the ground its middle is
	 * hidden behind the rim from two blocks away. So the points near the surface come first.
	 */
	private static final List<Vec3> SOURCE_POINTS = sourcePoints();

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

	/** The same for a side across each axis, and then the four corners of it: a player who stands beside the block looks at the nearest one to turn what they place. */
	private static final Map<Direction.Axis, List<Vec3>> SIDE_POINTS = Stream.of(Direction.Axis.values()).collect(Collectors.toMap(axis -> axis, Sight::sidePoints));

	/**
	 * Design choice: how far from the middle the points right at the edges are. Derived: 0.04 blocks from the edge, which shows beside an animal of 0.9 blocks in
	 * the middle of a gate. Cost: a few looks more for a block that is hidden otherwise.
	 */
	private static final double EDGE = 0.46;
	/** The same right at the edges to both sides, for a block that somebody stands in front of. */
	private static final Map<Direction.Axis, List<Vec3>> EDGE_POINTS = Stream.of(Direction.Axis.values()).collect(Collectors.toMap(axis -> axis, Sight::edgePoints));

	private static final String OUTSIDE = "that is outside the world";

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
		return of(player, eye, pos, ClipContext.Fluid.NONE);
	}

	/**
	 * The same for a source of water or lava, as an empty bucket meets it: it does not look through other sources, but through what
	 * flows.
	 */
	public static Sight ofSource(LocalPlayer player, Vec3 eye, BlockPos pos) {
		return of(player, eye, pos, ClipContext.Fluid.SOURCE_ONLY);
	}

	/** What the player would see of the block, and reach, if they stood elsewhere with the eyes at {@code eye}. */
	public static Sight from(LocalPlayer player, Vec3 eye, BlockPos pos) {
		return inReach(player, eye, pos) ? look(player, eye, pos, ClipContext.Fluid.NONE) : new Sight(null, null);
	}

	private static Sight of(LocalPlayer player, Vec3 eye, BlockPos pos, ClipContext.Fluid fluids) {
		return inReach(player, player.getEyePosition(), pos) ? look(player, eye, pos, fluids) : new Sight(null, null);
	}

	private static Sight look(LocalPlayer player, Vec3 eye, BlockPos pos, ClipContext.Fluid fluids) {
		BlockGetter level = player.level();
		boolean source = fluids == ClipContext.Fluid.SOURCE_ONLY;
		AABB box = source ? box(level.getFluidState(pos).getShape(level, pos), pos) : box(player, pos);
		double across = new Vec3(box.getXsize(), box.getYsize(), box.getZsize()).length();
		BlockPos blocker = null;
		boolean seen = false;
		for (Vec3 to : points(source ? SOURCE_POINTS : POINTS, box)) {
			BlockHitResult hit = look(player, eye, to, across, fluids);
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

	/** All that a block takes up in that place, or all of the place when nothing is there to look at. */
	public static AABB box(LocalPlayer player, BlockPos pos) {
		return box(player.level().getBlockState(pos).getShape(player.level(), pos), pos);
	}

	private static AABB box(VoxelShape shape, BlockPos pos) {
		return shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos);
	}

	/** To which points one looks to see something of a block of that size. */
	public static List<Vec3> points(AABB box) {
		return points(POINTS, box);
	}

	private static List<Vec3> points(List<Vec3> points, AABB box) {
		return points.stream().map(point -> box.getCenter().add(point.multiply(box.getXsize(), box.getYsize(), box.getZsize()))).toList();
	}

	/** The points on one side of a block that the player can click on with the eyes at {@code eye}, see {@link #untouchable}. */
	public static List<BlockHitResult> side(LocalPlayer player, Vec3 eye, BlockPos pos, Direction side) {
		return side(player, eye, pos, side, SIDE_POINTS.get(side.getAxis()));
	}

	/** The same right at the edges of that side. */
	public static List<BlockHitResult> edges(LocalPlayer player, Vec3 eye, BlockPos pos, Direction side) {
		return side(player, eye, pos, side, EDGE_POINTS.get(side.getAxis()));
	}

	private static List<BlockHitResult> side(LocalPlayer player, Vec3 eye, BlockPos pos, Direction side, List<Vec3> points) {
		List<BlockHitResult> hits = new ArrayList<>();
		VoxelShape shape = player.level().getBlockState(pos).getShape(player.level(), pos);
		if (shape.isEmpty() || BlockSurroundings.outside(player.level(), pos)) return hits;
		AABB box = shape.bounds().move(pos);
		Direction.Axis axis = side.getAxis();
		double plane = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(axis) : box.min(axis);
		boolean facesAway = (eye.get(axis) - plane) * side.getAxisDirection().getStep() <= 0;
		if (facesAway) return hits;
		for (Vec3 point : points) {
			Vec3 to = box.getCenter().add(point.multiply(box.getXsize(), box.getYsize(), box.getZsize())).with(axis, plane);
			BlockHitResult hit = look(player, eye, to, box.getSize(), ClipContext.Fluid.NONE);
			if (hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos) && hit.getDirection() == side
				&& hit.getLocation().closerThan(eye, player.blockInteractionRange())) hits.add(hit);
		}
		return hits;
	}

	/**
	 * The source of water or lava that the player sees, however far away, when they look at the surface of the one at {@code pos}, or null
	 * when a block hides it. In a lake it can be another one, nearer to them.
	 */
	public static BlockPos source(LocalPlayer player, Vec3 eye, BlockPos pos) {
		AABB box = player.level().getFluidState(pos).getAABB(player.level(), pos);
		Vec3 surface = box.getCenter().add(SOURCE_POINTS.getFirst().multiply(box.getXsize(), box.getYsize(), box.getZsize()));
		BlockHitResult hit = look(player, eye, surface, box.getSize(), ClipContext.Fluid.SOURCE_ONLY);
		boolean met = hit.getType() == HitResult.Type.BLOCK && BlockSurroundings.isSource(player.level().getBlockState(hit.getBlockPos()));
		return met ? hit.getBlockPos() : null;
	}

	/**
	 * What an item in hand meets that looks for its target by itself, such as a bucket, as the player looks now. Vanilla:
	 * {@code Item.getPlayerPOVHitResult}.
	 */
	public static BlockHitResult met(LocalPlayer player, ClipContext.Fluid fluids) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(Entity.calculateViewVector(player.getXRot(), player.getYRot()).scale(player.blockInteractionRange()));
		return player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, fluids, player));
	}

	/** What a look meets that goes to {@code to} and {@code beyond} it. */
	private static BlockHitResult look(LocalPlayer player, Vec3 eye, Vec3 to, double beyond, ClipContext.Fluid fluids) {
		Vec3 end = to.add(to.subtract(eye).normalize().scale(beyond));
		return player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, fluids, player));
	}

	private static List<Vec3> sidePoints(Direction.Axis across) {
		Set<Vec3> points = Stream.of(LOW_POINTS).map(point -> point.with(across, 0)).collect(Collectors.toCollection(LinkedHashSet::new));
		Direction.Axis along = across == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
		Direction.Axis up = across == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;
		for (double low : new double[] {-ASIDE, ASIDE}) {
			for (double aside : new double[] {-ASIDE, ASIDE}) points.add(Vec3.ZERO.with(along, aside).with(up, low));
		}
		return List.copyOf(points);
	}

	private static List<Vec3> edgePoints(Direction.Axis across) {
		Direction.Axis along = across == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
		Direction.Axis up = across == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;
		return Stream.of(-EDGE, EDGE).flatMap(aside -> Stream.of(ASIDE, 0.0, -ASIDE).map(high -> Vec3.ZERO.with(along, aside).with(up, high))).toList();
	}

	private static List<Vec3> sourcePoints() {
		double[] aside = {0, -ASIDE, ASIDE};
		List<Vec3> points = new ArrayList<>();
		for (double y : new double[] {ASIDE, 0, -ASIDE}) {
			for (double x : aside) {
				for (double z : aside) points.add(new Vec3(x, y, z));
			}
		}
		return points;
	}

	/** Why the player cannot get at the block at {@code pos} that this is the sight of: too far away, or something is in front. */
	public ToolResult obstacle(LocalPlayer player, BlockPos pos) {
		if (!inReach(player, player.getEyePosition(), pos)) return tooFar(player, pos);
		if (blocker == null) return null;
		return ToolResult.error(ErrorCode.CANNOT_REACH, BlockSurroundings.name(player.level(), blocker) + " is in front of "
			+ BlockSurroundings.text(pos), wayPast(player));
	}

	/**
	 * The same for one who wants something at {@code pos}. When there is none, it does not matter that the player does not get at it, so that nobody goes there in
	 * vain.
	 *
	 * @param there whether it is there, as far as the game knows
	 */
	public ToolResult obstacle(LocalPlayer player, BlockPos pos, boolean there) {
		return there || !player.level().isLoaded(pos) ? obstacle(player, pos) : null;
	}

	/**
	 * Why the player can neither click on the block at {@code pos} that this is the sight of nor hit it, although nothing is in front, or null. Vanilla does
	 * nothing beyond the border of the world and does not say so ({@code MultiPlayerGameMode.useItemOn} and {@code startDestroyBlock}).
	 */
	public ToolResult untouchable(LocalPlayer player, BlockPos pos) {
		if (aim == null) return tooFar(player, pos);
		return BlockSurroundings.outside(player.level(), pos) ? ToolResult.error(ErrorCode.NOT_ALLOWED, OUTSIDE) : null;
	}

	/** What to do about the block in front. */
	private String wayPast(LocalPlayer player) {
		if (BlockSurroundings.isSource(player.level().getBlockState(blocker))) return "take that one instead";
		return BlockSurroundings.mayBreak(player, blocker) ? "break that first with break_block, then call it again" : NextStep.from("a place from which you see the block");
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
		if (!spot && BlockSurroundings.outside(player.level(), pos)) return ToolResult.error(ErrorCode.NOT_ALLOWED, OUTSIDE, "pick another place");
		if (BlockSurroundings.nothing(player.level(), pos)) return spot ? null : noSide(pos);
		return sight.aim() == null ? tooFar(player, pos) : null;
	}

	/** The answer when the player sees nothing to click on so that something comes to {@code pos}. */
	private static ToolResult noSide(BlockPos pos) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "you see no side of a block beside " + BlockSurroundings.text(pos)
			+ " to place it against", "place a block beside it first, then call it again");
	}

	/**
	 * Whether the hand can reach some part of the place with the eyes there. Like vanilla's {@code Player.isWithinBlockInteractionRange}, whose box of the
	 * last block that an {@code int} can name wraps around, though, and then has the player in it.
	 */
	private static boolean inReach(LocalPlayer player, Vec3 eye, BlockPos pos) {
		AABB place = AABB.unitCubeFromLowerCorner(Vec3.atLowerCornerOf(pos));
		return place.distanceToSqr(eye) < Mth.square(player.blockInteractionRange());
	}

	public static ToolResult tooFar(LocalPlayer player, BlockPos pos) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, BlockSurroundings.text(pos) + " is too far away; you reach "
			+ player.blockInteractionRange() + " blocks from your eyes");
	}
}
