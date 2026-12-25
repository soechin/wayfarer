package wayfarer.core.writing;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/** Which of the books that the player carries is written in, and what the replies say. */
public final class BookRules {
	/**
	 * @param answer the reply when there is nothing to do, or null
	 * @param book   its place in the list, from 0
	 */
	public record Choice(ToolResult answer, int book) {
	}

	private BookRules() {
	}

	/**
	 * The book that the AI means. Without a number that is a blank one, or the only one with a text; and when one has this text already, there
	 * is nothing to do, so that a call that is made again does not use up a second book.
	 *
	 * @param books all that the player carries
	 * @param pages what is to be in it, or null to sign it as it is
	 */
	public static Choice choose(List<Book> books, WriteOrder order, List<String> pages) {
		Integer number = order.target().book();
		if (number != null) {
			ToolResult refused = Reading.notCarried(books, number, "call read_text without book to see which there are");
			return refused != null ? answered(refused) : check(books, number - 1, order, pages);
		}
		int same = first(books, book -> isDone(book, order, pages));
		if (same >= 0) return answered(already(books, same));
		if (first(books, book -> !book.isSigned()) < 0) {
			return answered(ToolResult.error(ErrorCode.NO_ITEM, "you carry no writable_book", "craft one with craft: it takes a book, an ink_sac and a feather"));
		}
		int blank = first(books, Book::isBlank);
		if (blank >= 0 && pages != null) return check(books, blank, order, pages);
		List<Integer> written = IntStream.range(0, books.size()).filter(i -> !books.get(i).isSigned() && !books.get(i).isBlank()).boxed().toList();
		if (written.size() > 1) {
			return answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "you carry " + written.size() + " writable_books with a text",
				"call read_text to see which there are, and give book"));
		}
		return check(books, written.isEmpty() ? blank : written.getFirst(), order, pages);
	}

	private static Choice check(List<Book> books, int index, WriteOrder order, List<String> pages) {
		Book book = books.get(index);
		if (isDone(book, order, pages)) return answered(already(books, index));
		if (book.isSigned()) return answered(notAllowed("book " + (index + 1) + " is signed, so nobody can write in it", "write in a writable_book"));
		if (pages == null) {
			return book.isBlank() ? answered(notAllowed("there is nothing in the writable_book to sign", "give text, too")) : new Choice(null, index);
		}
		if (book.isBlank() || order.replace() || book.pages().equals(pages)) return new Choice(null, index);
		return answered(notAllowed("the writable_book has a text already",
			"call read_text to read it; when you have written it yourself, or the user wants it changed, call write_text again with replace=true, otherwise craft a blank writable_book"));
	}

	/** Whether the book is as the AI wants to have it. */
	private static boolean isDone(Book book, WriteOrder order, List<String> pages) {
		return book.pages().equals(pages) && Objects.equals(book.title(), order.title());
	}

	private static int first(List<Book> books, Predicate<Book> wanted) {
		return IntStream.range(0, books.size()).filter(i -> wanted.test(books.get(i))).findFirst().orElse(-1);
	}

	private static ToolResult already(List<Book> books, int index) {
		return ToolResult.ok(reply(books, index).put("already", true));
	}

	/**
	 * Why nothing can be written in the book that was chosen when the call began, or null. The player can have sorted their books since then, so
	 * that another one has its number, and only the text of this one may go.
	 *
	 * @param now what is in its place now, or null if it is no book
	 */
	public static ToolResult refusal(Book now, Book chosen) {
		return chosen.equals(now) ? null : ToolResult.error(ErrorCode.NOT_WRITTEN, "the book was moved before the text could be written",
			"call read_text to see which you carry, then call write_text again");
	}

	/**
	 * Whether the server has written in the book.
	 *
	 * @param now    what is in its place now, or null if it is no book
	 * @param before what was in it before
	 */
	public static boolean isWritten(Book now, Book before, WriteOrder order) {
		if (now == null || now.isSigned() != (order.title() != null)) return false;
		return now.isSigned() || !now.pages().equals(before.pages());
	}

	/**
	 * The reply when the server has confirmed the text.
	 *
	 * @param books what the player carries now
	 * @param index the place of the book in the list
	 * @param pages those that were to be in it. A server can change them, such as bad words
	 */
	public static ToolResult written(List<Book> books, int index, List<String> pages) {
		return ToolResult.ok(reply(books, index).put("altered", books.get(index).pages().equals(pages) ? null : true));
	}

	private static Kv reply(List<Book> books, int index) {
		Book book = books.get(index);
		return Reading.head(Kv.of("OK").put("book", book.kind()).put("n", index + 1), book);
	}

	private static Choice answered(ToolResult answer) {
		return new Choice(answer, -1);
	}

	private static ToolResult notAllowed(String reason, String hint) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, reason, hint);
	}
}
