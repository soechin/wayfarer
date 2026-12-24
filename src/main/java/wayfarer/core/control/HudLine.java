package wayfarer.core.control;

/** The one line of HUD text: whether the AI can play, and what the player does by themselves or what it did last. */
public final class HudLine {
	private HudLine() {
	}

	/**
	 * @param running whether the MCP server started
	 * @param fighting the kinds of mobs that the player is fighting off by themselves, or null
	 * @param pauseKey the name of the key bound to pause, as the player sees it; shown only when it does something else than usual
	 */
	public static String text(boolean running, Control control, String fighting, String pauseKey) {
		if (!running) return "AI: off";
		if (control.paused()) return "AI: paused (" + pauseKey + " to resume)";
		if (fighting != null) return "AI: fighting off " + fighting + " (" + pauseKey + " to stop)";
		String last = control.lastTool();
		return "AI: " + (last == null ? "ready" : last);
	}
}
