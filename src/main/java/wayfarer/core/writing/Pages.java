package wayfarer.core.writing;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Puts the text of the AI on the pages of a book. */
public final class Pages {
	/** Vanilla: {@code WritableBookContent.MAX_PAGES}. */
	public static final int MOST = 100;
	/** Vanilla: the longest page that the server takes ({@code WritableBookContent.PAGE_EDIT_LENGTH}). */
	static final int MAX_LENGTH = 1024;
	/** Design choice: a line with only this begins a new page, as it stands for a break in many texts. Cost: no line can have only this. */
	private static final Pattern BREAK = Pattern.compile("(?m)^ *--- *$");

	/** @param refused why it does not fit, or null */
	public record Layout(ToolResult refused, List<String> pages) {
	}

	private Pages() {
	}

	/**
	 * Fills one page after the other, as if the text went on. Empty lines at the top and at the bottom of a page are left out.
	 *
	 * @param most  how many lines a page has
	 * @param lines where the lines begin that the game breaks a text into
	 */
	public static Layout of(String text, int most, Function<String, List<Integer>> lines) {
		List<String> pages = new ArrayList<>();
		for (String part : BREAK.split(text, -1)) fill(part, most, lines.apply(part), pages);
		if (pages.isEmpty()) return refused("there is nothing to write on any page", "give text");
		if (pages.size() > MOST) return refused("the text takes " + pages.size() + " pages, and a book has " + MOST, "shorten it, or write the rest in another book");
		// Only with letters that have no width.
		if (pages.stream().anyMatch(page -> page.length() > MAX_LENGTH)) return refused("a page has more than " + MAX_LENGTH + " characters", "shorten it");
		return new Layout(null, pages);
	}

	private static void fill(String text, int most, List<Integer> starts, List<String> pages) {
		int line = 0;
		while (line < starts.size()) {
			if (from(text, starts, line, 1).isBlank()) {
				line++;
			} else {
				pages.add(from(text, starts, line, most).stripTrailing());
				line += most;
			}
		}
	}

	/** So many lines from that one on, or as many as there are. */
	private static String from(String text, List<Integer> starts, int line, int count) {
		int end = line + count;
		return text.substring(starts.get(line), end < starts.size() ? starts.get(end) : text.length());
	}

	private static Layout refused(String reason, String hint) {
		return new Layout(ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, hint), List.of());
	}
}
