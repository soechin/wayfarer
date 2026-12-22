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

	/** Looks at the middle of the block first, then at points to its sides. */
	public static Sight of(LocalPlayer player, BlockPos pos) {
		BlockGetter level = player.level();
		Vec3 eye = player.getEyePosition();
		VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
		AABB box = shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos);
		BlockPos blocker = null;
		boolean seen = false;
		for (Vec3 point : POINTS) {
			Vec3 to = box.getCenter().add(point.multiply(box.getXsize(), box.getYsize(), box.getZsize()));
			BlockHitResult hit = level.clip(new ClipContext(eye, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
			if (hit.getType() == HitResult.Type.MISS) {
				seen = true;
			} else if (!hit.getBlockPos().equals(pos)) {
				if (blocker == null) blocker = hit.getBlockPos();
			} else if (hit.getLocation().closerThan(eye, player.blockInteractionRange())) {
				return new Sight(hit.getLocation(), null);
			} else {
				seen = true;
			}
		}
		return new Sight(null, seen ? null : blocker);
	}
}
