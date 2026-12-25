package wayfarer.core.writing;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * What the AI wants to write, and where: on a sign, or in a book that it carries. What it has left out is null.
 *
 * @param text    null to sign a book as it is
 * @param side    {@code front} or {@code back} of a sign, or null for the one that the player stands before
 * @param title   to sign a book with, after which nobody can change it
 * @param replace whether a text that is there may go
 */
public record WriteOrder(ReadTarget target, String text, String side, String title, boolean replace) {
	/** Vanilla: the longest title that a player can type ({@code BookSignScreen.init}). The server would take one of 32. */
	public static final int MAX_TITLE = 15;
	private static final List<String> SIDES = List.of("front", "back");

	public WriteOrder {
		text = text == null ? null : Lines.plain(text);
		title = title == null ? null : Lines.plain(title).replace('\n', ' ');
	}

	/**
	 * Why this cannot be meant like that, or null.
	 *
	 * @param allowed leaves out the characters that the game does not take
	 */
	public ToolResult refusal(UnaryOperator<String> allowed) {
		ToolResult refused = target.refusal();
		if (refused == null) refused = target.isPlace() ? onSign() : inBook();
		if (refused != null) return refused;
		return isAllowed(text, allowed) && isAllowed(title, allowed) ? null
			: invalid("the text has a character that the game does not allow in one", "leave out \u00a7 and control characters");
	}

	private ToolResult onSign() {
		if (title != null) return invalid("a sign has no title", "leave title out, or leave x, y and z out to write in a book");
		if (text == null) return invalid("missing text", null);
		return side == null || SIDES.contains(side) ? null : invalid("side must be front or back", null);
	}

	private ToolResult inBook() {
		if (side != null) return invalid("a book has no side", "leave side out, or give x, y and z to write on a sign");
		if (title == null) return text == null ? invalid("missing text", "give text, or a title to sign a book as it is") : null;
		return title.length() <= MAX_TITLE ? null : invalid("the title has " + title.length() + " characters, and there is room for " + MAX_TITLE, "shorten it");
	}

	private static boolean isAllowed(String text, UnaryOperator<String> allowed) {
		return text == null || text.equals(allowed.apply(text));
	}

	private static ToolResult invalid(String reason, String hint) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, hint);
	}
}
