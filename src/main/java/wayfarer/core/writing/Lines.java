package wayfarer.core.writing;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.ToIntFunction;

/** Puts the text of the AI on lines. */
public final class Lines {
	/** Vanilla: {@code SignText.LINES}. */
	public static final int ON_SIGN = 4;
	/** Vanilla: the longest line of a sign that the server takes ({@code ServerboundSignUpdatePacket.MAX_STRING_LENGTH}). */
	static final int MAX_LENGTH = 384;
	/** Vanilla: most small letters are five pixels wide, and there is one between two of them ({@code font/default.json}). */
	private static final int LETTER = 6;

	/** @param refused why it does not fit, or null */
	public record Layout(ToolResult refused, List<String> lines) {
	}

	private Lines() {
	}

	/** With one kind of line break, and spaces for tabs, which the game does not take. */
	static String plain(String text) {
		return text.replace("\r\n", "\n").replace('\r', '\n').replace('\t', ' ');
	}

	/**
	 * Why the text cannot be written, or null.
	 *
	 * @param allowed the text without the characters that the game does not take
	 */
	static ToolResult notAllowed(String text, String allowed) {
		return text.equals(allowed) ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "the text has a character that the game does not allow in one");
	}

	/**
	 * Puts a text on the four lines of a sign. One that is too wide goes on in the next line, after a space if there is one.
	 *
	 * @param most  how wide a line can be, in pixels
	 * @param width how wide a text is
	 */
	public static Layout onSign(String text, int most, ToIntFunction<String> width) {
		List<String> lines = new ArrayList<>();
		for (String line : text.split("\n", -1)) wrap(line.strip(), most, width, lines);
		if (lines.size() > ON_SIGN) {
			return refused("the text takes " + lines.size() + " lines, and a sign has " + ON_SIGN + ", each with room for about " + most / LETTER + " letters",
				"shorten it, or write the rest on another sign");
		}
		if (lines.stream().anyMatch(line -> line.length() > MAX_LENGTH)) return refused("a line has more than " + MAX_LENGTH + " characters", "shorten it");
		lines.addAll(Collections.nCopies(ON_SIGN - lines.size(), ""));
		return new Layout(null, lines);
	}

	private static Layout refused(String reason, String hint) {
		return new Layout(ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, hint), List.of());
	}

	private static void wrap(String line, int most, ToIntFunction<String> width, List<String> lines) {
		String rest = line;
		do {
			int end = end(rest, most, width);
			lines.add(rest.substring(0, end).stripTrailing());
			rest = rest.substring(end).stripLeading();
		} while (!rest.isEmpty());
	}

	/** How much of the text goes on one line: up to the last space, or when there is none, as many letters as fit, but at least one. */
	private static int end(String text, int most, ToIntFunction<String> width) {
		if (width.applyAsInt(text) <= most) return text.length();
		int space = 0;
		int end = text.offsetByCodePoints(0, 1);
		for (int next = end; width.applyAsInt(text.substring(0, next)) <= most; next = text.offsetByCodePoints(next, 1)) {
			end = next;
			if (text.charAt(next) == ' ') space = next;
		}
		return space > 0 ? space : end;
	}
}
