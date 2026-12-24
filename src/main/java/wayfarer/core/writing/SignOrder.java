package wayfarer.core.writing;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

/**
 * What the AI wants to write on a sign.
 *
 * @param side    {@code front} or {@code back}, or null for the one that the player stands before
 * @param replace whether a text that is there may go
 */
public record SignOrder(String text, String side, boolean replace) {
	private static final List<String> SIDES = List.of("front", "back");

	public SignOrder {
		text = Lines.plain(text);
	}

	/**
	 * Why this cannot be meant like that, or null.
	 *
	 * @param allowed the text without the characters that the game does not take
	 */
	public ToolResult refusal(String allowed) {
		if (side != null && !SIDES.contains(side)) return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "side must be front or back");
		return Lines.notAllowed(text, allowed);
	}
}
