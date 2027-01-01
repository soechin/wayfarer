package wayfarer.client.attacking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.Aside;
import wayfarer.client.control.AttackKey;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.Names;
import wayfarer.core.attacking.HitBack;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;

import java.util.Comparator;

/**
 * Lets the player hit back what flies at them, whatever they are doing. Vanilla: that works with the fireball of a ghast and with wind charges
 * ({@code EntityTypeTags.REDIRECTABLE_PROJECTILE}), with anything in hand and without waiting for the full charge ({@code Player.attack}). Client thread only.
 */
public final class HittingBack implements Aside {
	/**
	 * Derived: how near something has to be to be looked at. A click meets it 3 blocks from the eyes, up to 1.5 blocks beside its middle, and it flies less
	 * than 2 blocks in a tick, so what is farther away does not come into reach in the next one. Vanilla: {@code Player.DEFAULT_ENTITY_INTERACTION_RANGE},
	 * {@code Projectile.getPickRadius}, {@code AbstractHurtingProjectile.applyInertia}.
	 */
	private static final double WITHIN = 7;
	/** Design choice: so far from its rim the player looks at it, so that rounding does not make them miss. Cost: it is in reach that much later. */
	private static final double RIM = 0.05;

	/** What the player looks at since the last tick to hit it back, or null. */
	private Projectile aimed;

	@Override
	public Taken takes(LocalPlayer player, Action during) {
		if (player.isSpectator()) return Taken.NO;
		AttackKey attack = (AttackKey) Minecraft.getInstance();
		// Once is enough. Over a slow connection it goes on flying at the player for a while, and another hit would send it where they look by then.
		Projectile shot = player.level().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(WITHIN), one -> one.isPickable()
			&& !(one.getOwner() instanceof Player) && !attack.wayfarer$hasHitBack(one) && move(player, one) != HitBack.NONE && player.hasLineOfSight(one))
			.stream().min(Comparator.comparing(player::distanceToSqr)).orElse(null);
		HitBack move = shot == null ? HitBack.NONE : move(player, shot);
		aimed = shot;
		if (move == HitBack.NONE) return Taken.NO;
		UseKey use = (UseKey) Minecraft.getInstance();
		if (move == HitBack.HIT) {
			// Vanilla: nobody hits while they use an item, such as a shield.
			use.wayfarer$letGo();
			attack.wayfarer$hitBack(shot);
		} else if (player.isUsingItem()) {
			use.wayfarer$hold();
		}
		player.lookAt(EntityAnchorArgument.Anchor.EYES, move == HitBack.HIT ? nearest(player, shot) : away(player, shot));
		return Taken.STANDING;
	}

	@Override
	public Phrase quickMove() {
		return HudText.HITTING_BACK.of(Names.of(aimed.getType()));
	}

	private HitBack move(LocalPlayer player, Projectile shot) {
		Vec3 eye = player.getEyePosition();
		return HitBack.move(Math.sqrt(target(shot).distanceToSqr(eye)), Math.sqrt(next(shot).distanceToSqr(eye)), player.entityInteractionRange(), shot == aimed);
	}

	/** Where a click meets it. */
	private static AABB target(Projectile shot) {
		return shot.getBoundingBox().inflate(shot.getPickRadius());
	}

	private static AABB next(Projectile shot) {
		return target(shot).move(shot.getDeltaMovement());
	}

	/** Where it is to fly: at the one who shot it, or else to where it came from. */
	private static Vec3 away(LocalPlayer player, Projectile shot) {
		Entity shooter = shot.getOwner();
		return shooter == null ? player.getEyePosition().subtract(shot.getDeltaMovement()) : shooter.getBoundingBox().getCenter();
	}

	/** The nearest point where a click meets it, which is in reach the soonest. */
	private static Vec3 nearest(LocalPlayer player, Projectile shot) {
		AABB target = target(shot);
		Vec3 eye = player.getEyePosition();
		return target.contains(eye) ? target.getCenter() : new Vec3(Math.clamp(eye.x, target.minX + RIM, target.maxX - RIM),
			Math.clamp(eye.y, target.minY + RIM, target.maxY - RIM), Math.clamp(eye.z, target.minZ + RIM, target.maxZ - RIM));
	}
}
