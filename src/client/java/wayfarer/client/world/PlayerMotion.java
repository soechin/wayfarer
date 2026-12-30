package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.mixin.SpeedFactorInvoker;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Stride;

/** Reads how the player is moving. */
public final class PlayerMotion {
	private PlayerMotion() {
	}

	/** Whether nothing holds the player, so that they fall or are pushed farther. In lava they are in the air as well, unless they stand. What they ride holds them. */
	public static boolean inTheAir(LocalPlayer player) {
		return !player.isPassenger() && !player.onGround() && !player.isInWater() && !player.onClimbable();
	}

	public static Motion of(LocalPlayer player) {
		Vec3 v = player.getDeltaMovement();
		double friction = player.level().getBlockState(player.getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction();
		// Vanilla: Player.getSpeed is faster while they sprint, but how the player goes on is still open.
		double speed = player.getSpeed() / (player.isSprinting() ? Stride.SPRINT : 1);
		// Vanilla: Entity.move slows them down in every tick on soul sand and honey, where friction is as anywhere else. Not with Soul Speed, which that asks for, too.
		double kept = Body.keep(player.onGround(), friction) * ((SpeedFactorInvoker) player).wayfarer$getBlockSpeedFactor();
		return new Motion(player.getX(), player.getY(), player.getZ(), v.x, v.y, v.z, player.onGround(), player.horizontalCollision,
			Body.push(player.onGround(), speed, friction), kept);
	}
}
