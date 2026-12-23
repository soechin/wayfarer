package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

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
	 * Looks at the middle of the block first, then at points to its sides. Each look goes on to the far side of the block,
	 * because one such as a vine on two walls is empty in the middle.
	 */
	public static Sight of(LocalPlayer player, BlockPos pos) {
		BlockGetter level = player.level();
		Vec3 eye = player.getEyePosition();
		VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
		AABB box = shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos);
		double across = new Vec3(box.getXsize(), box.getYsize(), box.getZsize()).length();
		BlockPos blocker = null;
		boolean seen = false;
		for (Vec3 point : POINTS) {
			Vec3 to = box.getCenter().add(point.multiply(box.getXsize(), box.getYsize(), box.getZsize()));
			Vec3 end = to.add(to.subtract(eye).normalize().scale(across));
			BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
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

	/** Why the player cannot get at the block at {@code pos} that this is the sight of: too far away, or something is in front. */
	public ToolResult obstacle(LocalPlayer player, BlockPos pos) {
		if (!player.isWithinBlockInteractionRange(pos, 0)) return tooFar(player, pos);
		if (blocker == null) return null;
		return ToolResult.error(ErrorCode.CANNOT_REACH, BlockSurroundings.name(player.level(), blocker) + " is in front of "
			+ BlockSurroundings.text(pos), "break that first, or go where you can see the block");
	}

	public static ToolResult tooFar(LocalPlayer player, BlockPos pos) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, BlockSurroundings.text(pos) + " is too far away; you reach "
			+ player.blockInteractionRange() + " blocks from your eyes");
	}
}
