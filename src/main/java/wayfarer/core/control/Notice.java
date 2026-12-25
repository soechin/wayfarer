package wayfarer.core.control;

import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;

import java.util.Set;

/**
 * Something that has just happened, which the HUD line shows for a moment: a tool that failed, or one that is about to break. Only the last
 * one, so that they do not pile up. The MCP threads and the client thread tell of it, and the client thread shows it.
 */
public final class Notice {
	/** Design choice: long enough to read a line. Cost: what the AI does next is not shown for so long. */
	static final int SHOWN = 4 * WaitLimits.SECOND;
	/** The HUD line tells of these by itself. */
	private static final Set<ErrorCode> SHOWN_ANYWAY = Set.of(ErrorCode.PAUSED, ErrorCode.ATTACKED, ErrorCode.IN_LAVA);

	private Phrase text;
	private int left;

	public synchronized void tell(Phrase text) {
		this.text = text;
		left = SHOWN;
	}

	/** The call of a tool was answered with this error. */
	public void failed(String tool, ErrorCode error) {
		if (!SHOWN_ANYWAY.contains(error)) tell(HudText.FAILED.of(HudText.tool(tool), HudText.error(error)));
	}

	/** It has been shown for a game tick, see {@link HudLine#tick}. */
	synchronized void tick() {
		if (left > 0) left--;
	}

	/** What to show now, or null. */
	public synchronized Phrase text() {
		return left > 0 ? text : null;
	}
}
