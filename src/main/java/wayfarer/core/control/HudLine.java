package wayfarer.core.control;

import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** The line of HUD text: what the player does for the AI or by themselves, and whether the AI can play. What they have picked up is below it. */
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

	/**
	 * A game tick has passed. Without room for a notice, a warning waits until there is some, and a failure is over: after a fight it is no news any more.
	 *
	 * @param fighting whether the player is fighting, by themselves or for the AI
	 */
	public static void tick(Control control, boolean reacting, boolean fighting) {
		if (showsNotice(control, reacting)) control.notice().tick();
		else control.notice().goesOn();
		control.lastMove().tick();
		if (control.plays()) control.loot().tick(reacting || fighting);
		else control.loot().forget();
	}

	/**
	 * The {@link #text}, and below it what the player has picked up, if anything. Without the former there is neither. The parameters are the same.
	 */
	public static List<Phrase> lines(boolean running, Control control, boolean reacting, Phrase doing, String pauseKey) {
		Phrase text = text(running, control, reacting, doing, pauseKey);
		return text == null ? List.of() : Stream.of(text, control.plays() ? control.loot().text() : null).filter(Objects::nonNull).toList();
	}

	/**
	 * The text, or null while the AI does not play or has not called a tool yet, so that nothing is in the way of a player who plays alone.
	 *
	 * @param running  whether the MCP server started
	 * @param reacting whether the player is doing something by themselves, such as fighting off mobs
	 * @param doing    what the player is doing, or null while the AI thinks about its next call
	 * @param pauseKey the name of the key bound to pause, as the player sees it; shown only when it does something else than usual
	 */
	static Phrase text(boolean running, Control control, boolean reacting, Phrase doing, String pauseKey) {
		if (!running) return HudText.OFF.of();
		if (control.paused()) return HudText.PAUSED.of(pauseKey);
		Phrase move = control.lastMove().text();
		if (reacting) return HudText.REACTING.of(move == null ? doing : move, pauseKey);
		if (doing == null && !control.playing().goesOn()) return null;
		Phrase tool = control.lastTool() == null ? null : HudText.tool(control.lastTool());
		return Stream.of(control.notice().warning(), control.notice().failure(), move, doing, tool).filter(Objects::nonNull).findFirst().map(HudText.LINE::of).orElse(null);
	}
}
