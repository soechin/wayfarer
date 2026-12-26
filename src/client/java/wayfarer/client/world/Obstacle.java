package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;


/** What is no block and can be in front of one, so that the hand meets it instead: a mob, a painting or an armor stand. Client thread only. */
public final class Obstacle {
	private Obstacle() {
	}

	/** The first one between the eyes and that point, or null. As vanilla finds what is in the crosshair ({@code LocalPlayer.pick}). */
	public static Entity between(LocalPlayer player, Vec3 eye, Vec3 until) {
		EntityHitResult met = ProjectileUtil.getEntityHitResult(player, eye, until, new AABB(eye, until).inflate(1), EntitySelector.CAN_BE_PICKED, until.distanceToSqr(eye));
		return met == null ? null : met.getEntity();
	}

	/** Whether something in there hangs where nothing holds it any more, so that the server lets it drop soon. */
	public static boolean comesOff(LocalPlayer player, AABB area) {
		return !player.level().getEntitiesOfClass(BlockAttachedEntity.class, area, thing -> !thing.survives()).isEmpty();
	}

	/** What it is and where, such as {@code painting at 1,64,0}. */
	public static String name(Entity entity) {
		return MobSight.id(entity.getType()) + " at " + BlockSurroundings.text(entity.blockPosition());
	}
}
