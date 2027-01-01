package wayfarer.gametest;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** What the mod has drawn in the top-left corner of the screen. Client thread only. */
public final class HudFrames {
	/** Where the lines begin, as in {@code PauseControls}. */
	private static final int LEFT = 2;
	/** Where the first line is. Any other one is below it, in the same frame. */
	private static final int TOP = 2;
	/** The lines of each frame. Not every frame of the game is drawn. */
	private static final List<List<String>> FRAMES = new ArrayList<>();

	private HudFrames() {
	}

	/** To be called for every text that is drawn. */
	public static void draws(Component text, int x, int y) {
		if (x != LEFT) return;
		if (y == TOP) FRAMES.add(new ArrayList<>());
		if (!FRAMES.isEmpty()) FRAMES.getLast().add(text.getString());
	}

	/** Forgets all frames so far. */
	static void begin() {
		FRAMES.clear();
	}

	/** Those since {@link #begin}, as long as there is a first line. */
	static List<List<String>> all() {
		return List.copyOf(FRAMES);
	}
}
