package wayfarer.core.control;

import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;

/** The one line of HUD text: what the player does for the AI or by themselves, and whether the AI can play. */
public final class HudLine {
	private HudLine() {
	}

	/**
	 * Whether {@link #text} has room for a {@link Notice} now: the AI plays, and neither a pause nor what the player does by themselves has the line for itself.
	 *
	 * @param reacting whether the player is doing something by themselves, such as fighting off mobs
	 */
	public static boolean showsNotice(Control control, boolean reacting) {
		return control.plays() && !reacting;
	}

	/** A game tick has passed. It counts for a notice only when the line shows it, so that one from right before a fight is seen after it. */
	public static void tick(Control control, boolean reacting) {
		if (showsNotice(control, reacting)) control.notice().tick();
	}

	/**
	 * The text, or null while the AI does not play or has not called a tool yet, so that nothing is in the way of a player who plays alone.
	 *
	 * @param running  whether the MCP server started
	 * @param reacting whether the player is doing something by themselves, such as fighting off mobs
	 * @param doing    what the player is doing, or null while the AI thinks about its next call
	 * @param pauseKey the name of the key bound to pause, as the player sees it; shown only when it does something else than usual
	 */
	public static Phrase text(boolean running, Control control, boolean reacting, Phrase doing, String pauseKey) {
		if (!running) return HudText.OFF.of();
		if (control.paused()) return HudText.PAUSED.of(pauseKey);
		if (reacting) return HudText.REACTING.of(doing, pauseKey);
		if (doing == null && !control.playing().goesOn()) return null;
		Phrase notice = control.notice().text();
		if (notice != null) return HudText.LINE.of(notice);
		if (doing != null) return HudText.LINE.of(doing);
		return control.lastTool() == null ? null : HudText.LINE.of(HudText.tool(control.lastTool()));
	}
}
