package wayfarer.client.control;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.world.BlockChanges;
import wayfarer.core.control.LateScreen;

import java.util.ArrayList;
import java.util.List;

/**
 * Closes the screens that the server opens for an action that is over by then, such as one that ended with the attack of a mob. The AI cannot
 * close a screen, and while one is open the player does nothing for it and does not hit back. Client thread only.
 */
public final class LateScreens {
	/** @param kind what the server opens after the click */
	private record Expected(LocalPlayer player, Class<? extends Screen> kind, MouseHold mouse, LateScreen progress) {
		/** Closes it if it is open; answers whether there is nothing more to wait for. */
		boolean close(Minecraft mc) {
			// It belonged to the player from before: they left the world, respawned or changed dimension.
			if (mc.player != player) return true;
			mouse.remember();
			Screen screen = mc.gui.screen();
			BlockChanges changes = changes(player);
			return switch (progress.tick(kind.isInstance(screen), changes.wayfarer$lastSent(), changes.wayfarer$acknowledged())) {
				case WAITING -> false;
				case CLOSING -> {
					mouse.close(screen);
					yield true;
				}
				case OVER -> true;
			};
		}
	}

	private static final List<Expected> EXPECTED = new ArrayList<>();

	private LateScreens() {
	}

	/** To be called before the {@link PlayerControl} is made, so that no action meets such a screen. */
	public static void register() {
		ClientTickEvents.START_CLIENT_TICK.register(mc -> EXPECTED.removeIf(expected -> expected.close(mc)));
	}

	/**
	 * Closes the screen that comes after the player's last click, once it is there.
	 *
	 * @param mouse how the mouse was before
	 */
	static void expect(LocalPlayer player, Class<? extends Screen> kind, MouseHold mouse) {
		EXPECTED.add(new Expected(player, kind, mouse, new LateScreen(changes(player).wayfarer$lastSent())));
	}

	private static BlockChanges changes(LocalPlayer player) {
		return (BlockChanges) player.level();
	}
}
