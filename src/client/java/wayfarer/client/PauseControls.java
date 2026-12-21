package wayfarer.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import wayfarer.Wayfarer;
import wayfarer.core.control.Control;
import wayfarer.core.control.HudLine;

import java.util.function.BooleanSupplier;

/** The pause key and the HUD line that shows whether the AI can play. */
public final class PauseControls {
	/**
	 * Design choice: B is unbound in vanilla 26.4.1 and sits next to WASD, so the player can stop the AI without
	 * moving the left hand. F keys are free too but need fn on a Mac keyboard. Players can rebind it in Controls.
	 */
	public static final int DEFAULT_KEY = InputConstants.KEY_B;
	/** Design choice: the top-left corner is empty in the vanilla HUD unless the debug screen is open. */
	private static final int HUD_X = 2;
	private static final int HUD_Y = 2;
	/** Opaque white, ARGB. */
	private static final int HUD_COLOR = 0xFFFFFFFF;

	private PauseControls() {
	}

	/** Registers the key and the HUD line; {@code running} says whether the MCP server started. */
	public static KeyMapping register(Control control, BooleanSupplier running) {
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Wayfarer.MOD_ID, "main"));
		KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.wayfarer.pause", DEFAULT_KEY, category));
		ClientTickEvents.END_CLIENT_TICK.register(_ -> {
			while (key.consumeClick()) control.togglePause();
		});
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(Wayfarer.MOD_ID, "status"), g -> g.text(
			Minecraft.getInstance().font,
			HudLine.text(running.getAsBoolean(), control, key.getTranslatedKeyMessage().getString()),
			HUD_X, HUD_Y, HUD_COLOR));
		return key;
	}
}
