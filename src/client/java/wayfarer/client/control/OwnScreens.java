package wayfarer.client.control;

import net.minecraft.client.gui.screens.Screen;

import java.util.function.Predicate;

/**
 * Which screens an action has opened, and not the player, so that the pause key works there and nothing that the player types gets in. Client
 * thread only.
 */
public final class OwnScreens {
	/** What the action that is running has open or is opening, or null. */
	private static Predicate<Screen> own;

	private OwnScreens() {
	}

	/** To be called before the click that opens it, as it can be there before the next tick of the action. */
	public static void expect(Predicate<Screen> opened) {
		own = opened;
	}

	/** To be called at the end, so that the next one can be of the player. */
	public static void forget() {
		own = null;
	}

	/** Also of an action that is over, see {@link LateScreens}. */
	public static boolean contains(Screen screen) {
		return own != null && own.test(screen) || LateScreens.expects(screen);
	}
}
