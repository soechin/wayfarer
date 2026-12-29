package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.shooting.Flight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What an arrow meets that the player looses. It is followed up to the first block, also past what it would hit, because it can miss that. Adapted from
 * {@code Projectiles.trace} of blockagent. Client thread only.
 *
 * @param met   what it hits on the way, or could hit when it strays or that is not what it is meant for, the nearest first
 * @param block where it ends, or null when that is farther away than it was followed
 */
record ArrowPath(List<Entity> met, BlockHitResult block) {
	/** Vanilla: an arrow hits what is this near to it, though less in its first 8 ticks ({@code ProjectileUtil.computeMargin}). */
	private static final double MARGIN = 0.3;
	/** Vanilla: how far to the side it strays at most for each block ahead ({@code Projectile.getMovementToShoot}). */
	private static final double STRAYS = 0.0172275;
	/** Design choice: longer than an arrow flies on a flat way. Cost: what it could hit after that, such as below a cliff, is not seen. */
	private static final int TICKS = 100;

	/**
	 * @param target what it is meant for, or null
	 * @param box    where that was some ticks ago
	 * @param drift  how far it moves in a tick
	 * @param late   how many ticks lie between then and when the arrow begins to fly
	 */
	static ArrowPath of(LocalPlayer player, double yaw, double pitch, Entity target, AABB box, Vec3 drift, int late) {
		Vec3 from = start(player);
		Flight arrow = Flight.loosed(from.x, from.y, from.z, yaw, pitch);
		List<Entity> met = new ArrayList<>();
		for (int t = 1; t <= TICKS && player.level().isLoaded(BlockPos.containing(from)); t++) {
			Flight next = arrow.next(player.level().getFluidState(BlockPos.containing(from)).is(Fluids.WATER));
			Vec3 at = from;
			double aside = MARGIN + STRAYS * at.distanceTo(start(player));
			BlockHitResult block = player.level().clip(new ClipContext(at, new Vec3(next.x(), next.y(), next.z()), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			Vec3 to = block.getLocation();
			if (target != null && !met.contains(target) && isMet(box.move(drift.scale(late + t)), at, to, 0)) met.add(target);
			player.level().getEntities(player, new AABB(at, to).inflate(aside), one -> one != target && one.canBeHitByProjectile() && !met.contains(one)
				&& isMet(one.getBoundingBox(), at, to, aside)).stream().sorted(Comparator.comparing(one -> one.distanceToSqr(at))).forEach(met::add);
			if (block.getType() != HitResult.Type.MISS) return new ArrowPath(met, block);
			arrow = next;
			from = to;
		}
		return new ArrowPath(met, null);
	}

	/**
	 * Whether it ends in a block that it breaks, or lights when it burns. Vanilla: {@code onProjectileHit} in {@code DecoratedPotBlock}, {@code
	 * ChorusFlowerBlock} and {@code TntBlock}.
	 */
	boolean harmsItsEnd(Level level) {
		if (block == null) return false;
		Block end = level.getBlockState(block.getBlockPos()).getBlock();
		return end instanceof DecoratedPotBlock || end instanceof ChorusFlowerBlock || end instanceof TntBlock;
	}

	/** Where it begins. */
	static Vec3 start(LocalPlayer player) {
		return player.getEyePosition().subtract(0, Flight.BELOW_EYES, 0);
	}

	private static boolean isMet(AABB body, Vec3 from, Vec3 to, double aside) {
		AABB wide = body.inflate(aside);
		return wide.contains(from) || wide.clip(from, to).isPresent();
	}
}
