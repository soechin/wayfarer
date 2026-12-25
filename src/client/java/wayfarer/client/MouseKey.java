package wayfarer.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** The key that lets go of the mouse, so that the player can use other windows while the AI plays, and takes it back. */
public final class MouseKey {
	/**
	 * Design choice: Left Alt is unbound in vanilla ({@code Options.keyMappings}) and easy to reach. Cost: where Alt+Tab switches windows, that
	 * lets go of the mouse or takes it back as well. Players can rebind it in Controls.
	 */
	public static final int DEFAULT_KEY = InputConstants.KEY_LALT;

	private MouseKey() {
	}

	public static void register(KeyMapping.Category category) {
		KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.wayfarer.mouse", DEFAULT_KEY, category));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (key.consumeClick()) toggle(mc);
		});
	}

	/** Never with a screen open: vanilla counts no presses of a key there, and forgets those from before it opened. */
	private static void toggle(Minecraft mc) {
		if (mc.mouseHandler.isMouseGrabbed()) {
			mc.mouseHandler.releaseMouse();
		} else {
			mc.mouseHandler.grabMouse();
		}
	}
}
