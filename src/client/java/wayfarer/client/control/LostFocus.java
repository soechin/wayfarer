package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import wayfarer.core.control.Control;

/**
 * Vanilla opens the pause menu when another window is in front, which stops a singleplayer world, unless the player has turned that off with F3 + P. But
 * whoever lets the AI play writes to it in another window. So while the AI plays that menu does not open, and one that has opened before the AI began
 * goes away. A menu that the player has opened themselves stays. Client thread only.
 */
public final class LostFocus {
	private static Control control;
	/** The menu that vanilla has opened because of that, or null. */
	private static Screen menu;

	private LostFocus() {
	}

	public static void register(Control theirs) {
		control = theirs;
	}

	/** @param vanilla opens the menu unless a screen is open. Vanilla does it in every frame as long as another window is in front. */
	public static void pause(Minecraft mc, Runnable vanilla) {
		if (control.plays()) {
			if (menu != null && mc.gui.screen() == menu) mc.gui.setScreen(null);
			menu = null;
			return;
		}
		if (mc.gui.screen() != null) return;
		vanilla.run();
		menu = mc.gui.screen();
	}
}
