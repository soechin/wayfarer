package wayfarer.core.control;

import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;

import java.util.Set;

/**
 * Something that has just happened, which the HUD line shows for a moment: a tool that failed, or one that is about to break. Of each only the last
 * one, so that they do not pile up. The MCP threads and the client thread tell of it, and the client thread shows it.
 */
public final class Notice {
	/**
	 * Design choice: what comes next says more than what has failed, so this is short, and the next call takes its place at once. Cost: a long one cannot be
	 * read to its end, and whoever looks away misses it.
	 */
	static final int FAILURE = WaitLimits.SECOND;
	/** Design choice: twice as long, because it comes only once and the player can do something about it. Cost: what the AI does is not shown for so long. */
	static final int WARNING = 2 * WaitLimits.SECOND;
	/** The HUD line tells of these by itself. */
	private static final Set<ErrorCode> SHOWN_ANYWAY = Set.of(ErrorCode.PAUSED, ErrorCode.ATTACKED, ErrorCode.IN_LAVA);

	private Phrase failure;
	private int failureLeft;
	private Phrase warning;
	private int warningLeft;

	/** Something that the player has to know, such as that their pickaxe is about to break. */
	public synchronized void warn(Phrase text) {
		warning = text;
		warningLeft = WARNING;
	}

	/** The call of a tool was answered with this error. */
	public synchronized void failed(String tool, ErrorCode error) {
		if (SHOWN_ANYWAY.contains(error)) return;
		failure = HudText.FAILED.of(HudText.tool(tool), HudText.error(error));
		failureLeft = FAILURE;
	}

	/** Something else has come since, so that the last failure does not matter any more. */
	synchronized void goesOn() {
		failureLeft = 0;
	}

	/** A game tick has passed in which there was room for it, see {@link HudLine#tick}. */
	synchronized void tick() {
		if (failureLeft > 0) failureLeft--;
		if (warningLeft > 0) warningLeft--;
	}

	/** The failure to show now, or null. */
	public synchronized Phrase failure() {
		return failureLeft > 0 ? failure : null;
	}

	/** The warning to show now, or null. */
	synchronized Phrase warning() {
		return warningLeft > 0 ? warning : null;
	}
}
