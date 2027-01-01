package wayfarer.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.client.gui.screens.inventory.LecternScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.resources.Identifier;
import wayfarer.Wayfarer;
import wayfarer.client.control.OwnScreens;
import wayfarer.client.world.Names;
import wayfarer.core.control.Control;
import wayfarer.core.control.HudLine;
import wayfarer.core.hud.Phrase;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** The pause key and the HUD line that shows what the AI does and whether it can play. */
public final class PauseControls {
	/**
	 * Design choice: B sits next to WASD, so the player can stop the AI without moving the left hand. In vanilla only F3 + B does something
	 * ({@code Options.keyDebugShowHitboxes}), and Ctrl + B, on a Mac Cmd + B, which switches the narrator ({@code KeyboardHandler.keyPress}). Cost: the latter
	 * pauses or resumes the AI as well. Players can rebind it in Controls.
	 */
	public static final int DEFAULT_KEY = InputConstants.KEY_B;
	/**
	 * Design choice: the top-left corner is empty in the vanilla HUD unless the debug screen is open. Cost: the line overlaps with the beginning of that
	 * screen, and with what another mod shows there.
	 */
	private static final int HUD_X = 2;
	private static final int HUD_Y = 2;
	/** Design choice: so many pixels between two lines. Cost: they take that much more of the view. */
	private static final int HUD_GAP = 1;
	/** Opaque white, ARGB. */
	private static final int HUD_COLOR = 0xFFFFFFFF;

	private PauseControls() {
	}

	/**
	 * Registers the key and the HUD line.
	 *
	 * @param running  says whether the MCP server started
	 * @param reacting says whether the player is doing something by themselves, such as fighting off mobs
	 * @param fighting says whether they are fighting, by themselves or for the AI
	 * @param doing    says what the player is doing, or null
	 */
	public static void register(Control control, BooleanSupplier running, BooleanSupplier reacting, BooleanSupplier fighting,
		Supplier<Phrase> doing, KeyMapping.Category category) {
		KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.wayfarer.pause", DEFAULT_KEY, category));
		PauseKey pause = new PauseKey(key, control);
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			pause.tick();
			if (!mc.isPaused()) HudLine.tick(control, reacting.getAsBoolean(), fighting.getAsBoolean());
		});
		ScreenEvents.AFTER_INIT.register((_, screen, _, _) -> {
			if (screen instanceof CraftingScreen || screen instanceof AbstractFurnaceScreen<?> || screen instanceof ContainerScreen
				|| screen instanceof ShulkerBoxScreen || screen instanceof EnchantmentScreen || screen instanceof AnvilScreen
				|| screen instanceof GrindstoneScreen || screen instanceof SmithingScreen || screen instanceof StonecutterScreen
				|| screen instanceof BrewingStandScreen || screen instanceof MerchantScreen || screen instanceof LecternScreen
				|| screen instanceof AbstractSignEditScreen || screen instanceof InBedChatScreen || screen instanceof DeathScreen
				|| screen instanceof LevelLoadingScreen) pause.listenIn(screen);
		});
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(Wayfarer.MOD_ID, "status"), g -> {
			int y = HUD_Y;
			for (Phrase line : HudLine.lines(running.getAsBoolean(), control, reacting.getAsBoolean(), doing.get(), key.getTranslatedKeyMessage().getString())) {
				g.text(Minecraft.getInstance().font, Names.translated(line), HUD_X, y, HUD_COLOR);
				y += Minecraft.getInstance().font.lineHeight + HUD_GAP;
			}
		});
	}

	/** What the pause key does. Holding it counts as one press, so that the AI does not go on again while the player holds it. */
	private static final class PauseKey {
		private final KeyMapping key;
		private final Control control;
		/** Whether it is held since it has been pressed. */
		private boolean held;

		PauseKey(KeyMapping key, Control control) {
			this.key = key;
			this.control = control;
		}

		/** Vanilla counts presses while no screen is open, and a key that is held again and again ({@code KeyboardHandler.keyPress}). */
		void tick() {
			boolean pressed = false;
			while (key.consumeClick()) pressed = true;
			if (pressed && !held) control.togglePause();
			held = (pressed || held) && isDown();
		}

		/** Not {@link KeyMapping#isDown}, which is false while a screen is open. A mouse button is counted once, however long it is held. */
		private boolean isDown() {
			InputConstants.Key bound = KeyMappingHelper.getBoundKeyOf(key);
			return bound.getType() == InputConstants.Type.KEYBOARD && !key.isUnbound() && InputConstants.isKeyDown(bound.getValue());
		}

		/**
		 * Lets the key pause the AI in a screen that is open while the AI does something: in that of a crafting table, furnace, chest,
		 * enchanting table, anvil, grindstone, smithing table, stonecutter, brewing stand, villager, lectern or sign, in bed, and in the death screen
		 * and the loading screen after it, through which the AI respawns. It does not resume there. Cost: the player has to close such a screen that they
		 * opened themselves, to get up, or to respawn themselves, before they can resume. A chat message that they begin with this letter in bed
		 * pauses the AI instead.
		 */
		void listenIn(Screen screen) {
			// Pressed in the same tick in which the screen opened: vanilla has forgotten that press by now (Gui.setScreen).
			if (isDown() && !held && !typing(screen)) pause();
			ScreenKeyboardEvents.beforeKeyPress(screen).register((_, _) -> {
				if (isWrittenByAi(screen)) screen.clearFocus();
			});
			ScreenKeyboardEvents.afterKeyPress(screen).register((_, event) -> {
				if (key.matches(event) && !typing(screen)) pause();
			});
			// Its letter comes after the key, and would stay in the chat that is open in bed.
			ScreenKeyboardEvents.allowCharType(screen).register((_, _) -> !held && !isWrittenByAi(screen));
			ScreenMouseEvents.afterMouseClick(screen).register((_, event, consumed) -> {
				if (key.matchesMouse(event)) pause();
				return consumed;
			});
		}

		/**
		 * Whether what the player types would change a text that is up to the AI: a name that an item then gets, or what is on a sign. Vanilla
		 * puts the cursor there by itself ({@code AnvilScreen.slotChanged}, {@code AbstractSignEditScreen.setInitialFocus}), so this does not
		 * take a click.
		 */
		private static boolean isWrittenByAi(Screen screen) {
			return (screen instanceof AnvilScreen || screen instanceof AbstractSignEditScreen) && OwnScreens.contains(screen);
		}

		/**
		 * Whether the player is writing something: in the search field of the recipe book, in the chat once there is a letter in it, a name at an
		 * anvil, or on a sign. Vanilla: that screen says so also without a cursor ({@code AbstractSignEditScreen.isInputCaptured}).
		 */
		private static boolean typing(Screen screen) {
			if (isWrittenByAi(screen)) return false;
			boolean nothingYet = screen instanceof InBedChatScreen && screen.getFocused() instanceof EditBox chat && chat.getValue().isEmpty();
			return screen.isInputCaptured() && !nothingYet;
		}

		private void pause() {
			held = true;
			if (!control.paused()) control.togglePause();
		}
	}
}
