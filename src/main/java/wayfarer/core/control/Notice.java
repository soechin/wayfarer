package wayfarer.core.control;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Set;

/**
 * Something that has just happened, which the HUD line shows for a moment: a tool that failed, or one that is about to break. Only the last
 * one, so that they do not pile up. The MCP threads and the client thread tell of it, and the client thread shows it.
 */
public final class Notice {
	/** Design choice: long enough to read a line. Cost: what the AI does next is not shown for so long. */
	static final int SHOWN = 4 * WaitLimits.SECOND;
	/**
	 * Design choice: the longest reason, so that the line stays on the screen. Measured on a screenshot: a letter is about 5 pixels of the GUI
	 * wide, so this is 300 of the 480 that a screen of 1920 pixels has at scale 4. Cost: the end of a long reason is not shown.
	 */
	static final int LONGEST = 60;
	/** The HUD line tells of these by itself. */
	private static final Set<ErrorCode> SHOWN_ANYWAY = Set.of(ErrorCode.PAUSED, ErrorCode.ATTACKED);

	private String text;
	private int left;

	public synchronized void tell(String text) {
		this.text = text;
		left = SHOWN;
	}

	/** The call of a tool was answered with an error. */
	public void failed(String tool, ToolResult error) {
		if (!SHOWN_ANYWAY.contains(error.code())) tell(tool + " failed: " + shortened(error.reason()));
	}

	/** It has been shown for a game tick, see {@link HudLine#tick}. */
	synchronized void tick() {
		if (left > 0) left--;
	}

	/** What to show now, or null. */
	public synchronized String text() {
		return left > 0 ? text : null;
	}

	/** Up to the first semicolon, after which reasons go into details, and no longer than {@link #LONGEST}, with whole words. */
	private static String shortened(String reason) {
		String main = reason.split(";", 2)[0];
		if (main.length() <= LONGEST) return main;
		int end = main.lastIndexOf(' ', LONGEST - 1);
		return main.substring(0, end > 0 ? end : LONGEST - 1) + "…";
	}
}
