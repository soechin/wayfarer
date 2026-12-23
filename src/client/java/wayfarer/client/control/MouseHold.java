package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Whether the game holds the mouse, so that it stays that way when an action closes a screen that it has opened. Vanilla then takes
 * the mouse, also from a player who uses it elsewhere. Client thread only.
 */
public final class MouseHold {
	private boolean grabbed;

	/** Remembers how it is now; to be called in every tick of the action. With a screen open the game never holds the mouse. */
	public void remember() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() == null) grabbed = mc.mouseHandler.isMouseGrabbed();
	}

	/** Closes the screen as the player would with Esc, and leaves the mouse as it was before it opened. */
	public void close(Screen screen) {
		screen.onClose();
		restore();
	}

	/** Leaves the mouse as it was before a screen opened that is closed now. */
	public void restore() {
		if (!grabbed) Minecraft.getInstance().mouseHandler.releaseMouse();
	}
}
