package wayfarer.core.control;

/** The one line of HUD text: whether the AI can play, and what it did last. */
public final class HudLine {
	private HudLine() {
	}

	/**
	 * @param running whether the MCP server started
	 * @param pauseKey the name of the key bound to pause, as the player sees it
	 */
	public static String text(boolean running, Control control, String pauseKey) {
		if (!running) return "AI: off";
		if (control.paused()) return "AI: paused (" + pauseKey + " to resume)";
		String last = control.lastTool();
		return "AI: " + (last == null ? "ready" : last) + " (" + pauseKey + " to pause)";
	}
}
