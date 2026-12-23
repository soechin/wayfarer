package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Motion;

/** Reads how the player is moving. */
public final class PlayerMotion {
	private PlayerMotion() {
	}

	public static Motion of(LocalPlayer player) {
		Vec3 v = player.getDeltaMovement();
		double friction = player.level().getBlockState(player.getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction();
		return new Motion(player.getX(), player.getY(), player.getZ(), v.x, v.z, player.onGround(), player.horizontalCollision,
			Body.push(player.onGround(), player.getSpeed(), friction), Body.keep(player.onGround(), friction));
	}
}
