package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.picturing.PictureTarget;
import wayfarer.core.picturing.View;

/**
 * Lets the camera look at what the AI wants to have a picture of, for as long as that takes. The player turns to nothing meanwhile, so neither the server nor a
 * mob notices, and whatever they are doing goes on. Client thread only.
 */
public final class PictureCamera {
	/** Null while the camera is where the player looks. */
	private static PictureTarget target;

	private PictureCamera() {
	}

	public static void aim(PictureTarget at) {
		target = at;
		Minecraft.getInstance().gameRenderer.setRenderBlockOutline(false);
	}

	/** The camera looks where the player does again. */
	public static void release() {
		target = null;
		Minecraft.getInstance().gameRenderer.setRenderBlockOutline(true);
	}

	/** Whether what is drawn now is for a picture, so that nothing belongs there which is not in the world. */
	public static boolean isAimed() {
		return target != null;
	}

	/** Whether the camera is away from the player. */
	public static boolean isFromAbove() {
		return target.isFromAbove();
	}

	/** From where the camera looks, and to where, while the eyes of the player are at {@code eyes}. */
	public static View view(Vec3 eyes) {
		return new View(eyes.x, eyes.y + target.up(), eyes.z, target.middle());
	}
}
