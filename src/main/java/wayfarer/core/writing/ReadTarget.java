package wayfarer.core.writing;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Objects;
import java.util.stream.Stream;

/**
 * What the AI wants to read or write on: what is at a position, or without one a book that it carries. What it has left out is null.
 *
 * @param book which one of the books that it carries, from 1
 * @param page the first page that it wants to read, from 1; null for writing
 */
public record ReadTarget(Integer x, Integer y, Integer z, Integer book, Integer page) {
	public boolean isPlace() {
		return x != null && y != null && z != null;
	}

	/** The first page to tell. */
	public int from() {
		return page == null ? 1 : page;
	}

	/** Why this cannot be meant like that, or null. */
	public ToolResult refusal() {
		boolean position = Stream.of(x, y, z).anyMatch(Objects::nonNull);
		if (position && !isPlace()) return invalid("a position needs x, y and z", "give all three for a sign or a lectern, or none of them for a book that you carry");
		if (position && book != null) return invalid("book is for one that you carry, and not for a position", "leave one of them out");
		return page == null || page >= 1 ? null : invalid("page must be at least 1", null);
	}

	private static ToolResult invalid(String reason, String hint) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, hint);
	}
}
