package wayfarer.gametest;

import java.util.ArrayList;
import java.util.List;

/**
 * Lets the numbers of an open menu, such as how long a furnace still burns, come a tick after the items in it. The server sends them right
 * after one another, so that otherwise only chance puts a tick of the client in between. Client thread only.
 */
public final class LateNumbers {
	private static boolean late;
	private static final List<Runnable> HELD = new ArrayList<>();

	private LateNumbers() {
	}

	/** Whether they are late from now on. */
	static void set(boolean on) {
		late = on;
	}

	/** Called in place of a number that has arrived; answers whether it comes later. */
	public static boolean takes(Runnable number) {
		if (late) HELD.add(number);
		return late;
	}

	/** To be called at the end of every tick. */
	static void arrive() {
		HELD.forEach(Runnable::run);
		HELD.clear();
	}
}
