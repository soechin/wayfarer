package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** What the mod has drawn in the top-left corner of the screen. */
public final class HudFrames {
	/** Where the lines begin, as in {@code PauseControls}. */
	private static final int LEFT = 2;
	/** Where the first line is. Any other one is below it, in the same frame. */
	private static final int TOP = 2;
	/** The lines of each frame. Not every frame of the game is drawn. */
	private static final List<List<String>> FRAMES = new ArrayList<>();

	private HudFrames() {
	}

	/** To be called on the client thread for every text that is drawn. */
	public static void draws(Component text, int x, int y) {
		if (x != LEFT) return;
		if (y == TOP) FRAMES.add(new ArrayList<>());
		if (!FRAMES.isEmpty()) FRAMES.getLast().add(text.getString());
	}

	/** Forgets all frames so far. To be called on the thread of the test, as the next two. */
	static void begin(ClientGameTestContext ctx) {
		ctx.runOnClient(_ -> FRAMES.clear());
	}

	/** Those since {@link #begin} that had a first line, each once. */
	static List<List<String>> all(ClientGameTestContext ctx) {
		return ctx.computeOnClient(_ -> FRAMES.stream().distinct().toList());
	}

	/** That this was the first line at some time since {@link #begin}. */
	static void expect(ClientGameTestContext ctx, String line) {
		List<List<String>> all = all(ctx);
		if (all.stream().noneMatch(lines -> lines.getFirst().equals(line))) throw new AssertionError("the screen should have shown <" + line + ">, but showed " + all);
	}
}
