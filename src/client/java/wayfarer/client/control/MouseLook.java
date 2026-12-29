package wayfarer.client.control;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import wayfarer.core.control.FreeLook;

/**
 * Lets the player look around with the mouse while an action moves them: only the camera turns. What the player faces stays up to the action, and so does what
 * they aim at, because vanilla takes that from the player and not from the camera ({@code LocalPlayer.raycastHitResult}). Client thread only.
 */
public final class MouseLook {
	private static final FreeLook LOOK = new FreeLook();
	private static PlayerControl control;

	private MouseLook() {
	}

	/** To be called after {@code theirs} is registered for the start of the ticks, so that no frame comes between what both do. */
	public static void register(PlayerControl theirs) {
		control = theirs;
		ClientTickEvents.START_CLIENT_TICK.register(MouseLook::tick);
	}

	private static void tick(Minecraft mc) {
		if (!LOOK.tick(isMoved()) || mc.player == null) return;
		mc.player.setYRot(LOOK.yaw());
		mc.player.setXRot(LOOK.pitch());
	}

	/** There is no control without a folder for the connection info. */
	private static boolean isMoved() {
		return control != null && control.watched() != null;
	}

	/**
	 * The player has moved the mouse.
	 *
	 * @param vanilla turns the player by that. It turns the camera here as well, so that this keeps to the same speed and limits.
	 */
	public static void turn(LocalPlayer player, Runnable vanilla) {
		if (!LOOK.isFree() && !isMoved()) {
			vanilla.run();
			LOOK.turned(player.getYRot(), player.getXRot(), false);
			return;
		}
		float yaw = player.getYRot();
		float pitch = player.getXRot();
		float yawBefore = player.yRotO;
		float pitchBefore = player.xRotO;
		if (LOOK.isFree()) {
			player.setYRot(LOOK.yaw());
			player.setXRot(LOOK.pitch());
		}
		vanilla.run();
		LOOK.turned(player.getYRot(), player.getXRot(), true);
		player.setYRot(yaw);
		player.setXRot(pitch);
		player.yRotO = yawBefore;
		player.xRotO = pitchBefore;
	}

	/** To which side the camera looks that is at the eyes of {@code seen}. */
	public static float yaw(Entity seen, float vanilla) {
		return isFree(seen) ? LOOK.yaw() : vanilla;
	}

	/** The same for how far down. */
	public static float pitch(Entity seen, float vanilla) {
		return isFree(seen) ? LOOK.pitch() : vanilla;
	}

	/** A spectator can look through the eyes of somebody else. */
	private static boolean isFree(Entity seen) {
		return LOOK.isFree() && seen == Minecraft.getInstance().player;
	}
}
