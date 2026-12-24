package wayfarer.core.control;

/** The one line of HUD text: what the player does for the AI or by themselves, and whether the AI can play. */
public final class HudLine {
	private HudLine() {
	}

	/**
	 * The text, or null while the AI does not play, so that nothing is in the way of a player who plays alone.
	 *
	 * @param running whether the MCP server started
	 * @param fighting the kinds of mobs that the player is fighting off by themselves, or null
	 * @param doing    what the player is doing for the AI, or null while it thinks about its next call
	 * @param pauseKey the name of the key bound to pause, as the player sees it; shown only when it does something else than usual
	 */
	public static String text(boolean running, Control control, String fighting, String doing, String pauseKey) {
		if (!running) return "AI: off";
		if (control.paused()) return "AI: paused (" + pauseKey + " to resume)";
		if (fighting != null) return "AI: fighting off " + fighting + " (" + pauseKey + " to stop)";
		if (doing == null && !control.playing().goesOn()) return null;
		String notice = control.notice().text();
		if (notice != null) return "AI: " + notice;
		return "AI: " + (doing == null ? control.lastTool() : doing);
	}
}
