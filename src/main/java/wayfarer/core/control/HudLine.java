package wayfarer.core.control;

import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;

import java.util.Objects;
import java.util.stream.Stream;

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

	/** A game tick has passed. Without room for a notice, a warning waits until there is some, and a failure is over: after a fight it is no news any more. */
	public static void tick(Control control, boolean reacting) {
		if (showsNotice(control, reacting)) control.notice().tick();
		else control.notice().goesOn();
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
		Phrase tool = control.lastTool() == null ? null : HudText.tool(control.lastTool());
		return Stream.of(control.notice().warning(), control.notice().failure(), doing, tool).filter(Objects::nonNull).findFirst().map(HudText.LINE::of).orElse(null);
	}
}
