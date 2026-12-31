package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.Aside;
import wayfarer.client.world.Breath;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.attacking.Fireball;

import java.util.Comparator;

/**
 * Lets the player raise the shield in their off hand, whatever they are doing, against what flies at them: a fireball that cannot be hit back, such as that of a
 * blaze, and the ender dragon. Vanilla: a fireball that is blocked neither burns nor pushes them, and one that they step aside from sets fire to the ground
 * ({@code SmallFireball.onHitEntity} and {@code onHitBlock}). Measured: a wing of the dragon threw a player who just stood there 13 blocks away, and one behind a
 * shield it neither hurt nor moved. Client thread only.
 */
public final class Blocking implements Aside {
	/** Derived: what is farther away does not hit within {@link Fireball#NOTICE}. Vanilla: none is faster than 1.9 blocks in a tick. */
	private static final double WITHIN = 2 * Fireball.NOTICE;
	/** Vanilla: a shot hits what is this near to it ({@code ProjectileUtil.computeMargin}). */
	private static final double MARGIN = 0.3;
	/**
	 * Design choice: what flies by nearer than this hits, too, because the next step could take the player into it. Measured: of 36 crossings and fights with a blaze,
	 * the 3 shots that got past the shield all did that. Cost: they stop for shots that would have missed.
	 */
	private static final double STEP = 0.5;

	/** What the player has raised the shield against in the last tick, or null. */
	private AbstractHurtingProjectile blocked;
	private final DragonPassing dragons = new DragonPassing();

	@Override
	public Taken takes(LocalPlayer player, Action during) {
		Vec3 dragon = dragons.next(player, Fireball.NOTICE);
		// One who jumps over a gap has to get to the other side, and one in lava out of it.
		boolean mayStop = !player.isSpectator() && !PlayerMotion.inTheAir(player) && !player.isInLava() && Shield.isReady(player);
		blocked = mayStop && (during == null || !during.weighsShots()) ? next(player) : null;
		Vec3 from = blocked != null ? from(player) : mayStop && dragon != null && stopsFor(player) ? dragon : null;
		if (from == null) return Taken.NO;
		new Shield(player).raise();
		player.lookAt(EntityAnchorArgument.Anchor.EYES, from);
		return Taken.STANDING;
	}

	/** Vanilla: what counts is on which side of the player it is when it hits, and that can be behind them when it comes from above. */
	private Vec3 from(LocalPlayer player) {
		Vec3 hit = meets(blocked, player.getBoundingBox().inflate(MARGIN), Vec3.ZERO);
		return hit == null ? blocked.position() : hit;
	}

	/**
	 * Whether they stop for a dragon that is about to touch them. A fight with other mobs does not reckon with it, so they do so also then. Vanilla: no shield stops
	 * its breath, so whoever is in that gets out of it instead. Cost: they do not hit it while it flies past them, and stop for one that turns away before it is
	 * there.
	 */
	private static boolean stopsFor(LocalPlayer player) {
		return !player.getAbilities().invulnerable && !Breath.hurts(player);
	}

	/** The nearest that hits, or that the player has stopped for and that has not flown by: whoever lowered the shield and went on could walk into it. */
	private AbstractHurtingProjectile next(LocalPlayer player) {
		return player.level().getEntitiesOfClass(AbstractHurtingProjectile.class, player.getBoundingBox().inflate(WITHIN),
			one -> !one.isPickable() && !(one.getOwner() instanceof Player) && (one == blocked && comes(player, one) || hits(player, one)) && player.hasLineOfSight(one))
			.stream().min(Comparator.comparing(player::distanceToSqr)).orElse(null);
	}

	private static boolean comes(LocalPlayer player, AbstractHurtingProjectile shot) {
		return shot.getDeltaMovement().dot(player.position().subtract(shot.position())) > 0;
	}

	/** Whether it hits the player soon when they stop or go on as they do. */
	private static boolean hits(LocalPlayer player, AbstractHurtingProjectile shot) {
		// Not getDeltaMovement, which is what friction has left of it for the next tick.
		Vec3 walk = player.position().subtract(player.oldPosition()).horizontal();
		return meets(shot, player.getBoundingBox().inflate(MARGIN + STEP, MARGIN, MARGIN + STEP), walk) != null;
	}

	/** Where it soon meets a body that goes there with so much in every tick or stands still, or null. */
	private static Vec3 meets(AbstractHurtingProjectile shot, AABB body, Vec3 walk) {
		Vec3 way = shot.getDeltaMovement().normalize();
		Fireball flight = new Fireball(shot.getDeltaMovement().length(), shot.accelerationPower);
		Vec3 from = shot.position();
		for (int t = 1; t <= Fireball.NOTICE; t++) {
			flight = flight.next();
			Vec3 to = from.add(way.scale(flight.speed()));
			AABB there = body.expandTowards(walk.scale(t));
			if (there.contains(from)) return from;
			Vec3 met = there.clip(from, to).orElse(null);
			if (met != null) return met;
			from = to;
		}
		return null;
	}
}
