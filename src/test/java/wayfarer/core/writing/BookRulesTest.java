package wayfarer.core.writing;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookRulesTest {
	private static final List<String> TEXT = List.of("New", "text");
	private static final Book BLANK = new Book("writable_book", null, null, List.of());
	private static final Book EMPTY_PAGES = new Book("writable_book", null, null, List.of("", " "));
	private static final Book DIARY = new Book("writable_book", null, null, List.of("Day 1"));
	private static final Book SIGNED = new Book("written_book", "The Mine", "Old Bob", List.of("Go down."));

	private static WriteOrder order(Integer book, String title, boolean replace) {
		return new WriteOrder(new ReadTarget(null, null, null, book, null), "New text", null, title, replace);
	}

	private static void chosen(int expected, List<Book> books, WriteOrder order, List<String> pages) {
		BookRules.Choice choice = BookRules.choose(books, order, pages);
		assertNull(choice.answer());
		assertEquals(expected, choice.book());
	}

	private static void answered(String expected, List<Book> books, WriteOrder order, List<String> pages) {
		assertEquals(expected, BookRules.choose(books, order, pages).answer().text());
	}

	@Test
	void aBlankBookIsTakenFirst() {
		chosen(2, List.of(SIGNED, DIARY, BLANK), order(null, null, false), TEXT);
		chosen(1, List.of(DIARY, EMPTY_PAGES), order(null, "Title", true), TEXT);
		chosen(0, List.of(BLANK, DIARY), order(null, null, false), TEXT);
	}

	@Test
	void aTextIsOnlyReplacedWhenTheAiSaysSo() {
		String refused = "ERR NOT_ALLOWED | the writable_book has a text already"
			+ " | hint=call read_text to read it; when you have written it yourself, or the user wants it changed, call write_text again with replace=true, otherwise craft a blank writable_book";
		answered(refused, List.of(SIGNED, DIARY), order(null, null, false), TEXT);
		answered(refused, List.of(DIARY, BLANK), order(1, null, false), TEXT);
		chosen(1, List.of(SIGNED, DIARY), order(null, null, true), TEXT);
		chosen(0, List.of(DIARY, BLANK), order(1, null, true), TEXT);
	}

	@Test
	void theAiSaysWhichOfSeveralItMeans() {
		answered("ERR INVALID_ARGUMENT | you carry 2 writable_books with a text | hint=call read_text to see which there are, and give book",
			List.of(DIARY, DIARY), order(null, null, true), TEXT);
		chosen(1, List.of(DIARY, DIARY), order(2, null, true), TEXT);
		answered("ERR INVALID_ARGUMENT | there is no book 3, you carry 2 | hint=call read_text without book to see which there are",
			List.of(DIARY, DIARY), order(3, null, true), TEXT);
	}

	@Test
	void nobodyWritesInASignedBook() {
		answered("ERR NOT_ALLOWED | book 1 is signed, so nobody can write in it | hint=write in a writable_book", List.of(SIGNED, BLANK), order(1, null, true), TEXT);
		answered("ERR NO_ITEM | you carry no writable_book"
				+ " | hint=craft one with craft: it takes a book, an ink_sac and a feather", List.of(SIGNED), order(null, null, true), TEXT);
	}

	@Test
	void aBookIsSignedAsItIs() {
		chosen(1, List.of(BLANK, DIARY), order(null, "Diary", false), null);
		chosen(0, List.of(DIARY), order(1, "Diary", false), null);
		String nothing = "ERR NOT_ALLOWED | there is nothing in the writable_book to sign | hint=give text, too";
		answered(nothing, List.of(BLANK), order(null, "Diary", false), null);
		answered(nothing, List.of(DIARY, BLANK), order(2, "Diary", false), null);
	}

	@Test
	void whatIsThereAlreadyIsNotWrittenAgain() {
		Book same = new Book("writable_book", null, null, TEXT);
		answered("OK book=writable_book n=2 pages=2 already=true", List.of(BLANK, same), order(null, null, false), TEXT);
		answered("OK book=writable_book n=2 pages=2 already=true", List.of(BLANK, same), order(2, null, false), TEXT);
		Book signed = new Book("written_book", "Title", "Steve", TEXT);
		answered("OK book=written_book n=1 title=\"Title\" by=Steve pages=2 already=true", List.of(signed, BLANK), order(null, "Title", false), TEXT);
		// Another one of the same, when the AI says in which book.
		chosen(1, List.of(same, BLANK), order(2, null, false), TEXT);
		// Only the title is new.
		chosen(0, List.of(same), order(null, "Title", false), TEXT);
	}

	@Test
	void onlyTheBookThatWasChosenIsWrittenIn() {
		assertNull(BookRules.refusal(new Book("writable_book", null, null, List.of("Day 1")), DIARY));
		String moved = "ERR NOT_WRITTEN | the book was moved before the text could be written | hint=call read_text to see which you carry, then call write_text again";
		assertEquals(moved, BookRules.refusal(BLANK, DIARY).text());
		assertEquals(moved, BookRules.refusal(DIARY, BLANK).text());
		assertEquals(moved, BookRules.refusal(null, DIARY).text());
	}

	@Test
	void itIsWrittenOnceTheServerHasAnotherBookThere() {
		WriteOrder open = order(null, null, false);
		assertFalse(BookRules.isWritten(null, BLANK, open));
		assertFalse(BookRules.isWritten(BLANK, BLANK, open));
		assertTrue(BookRules.isWritten(DIARY, BLANK, open));
		assertFalse(BookRules.isWritten(SIGNED, BLANK, open));
		WriteOrder signed = order(null, "The Mine", false);
		assertFalse(BookRules.isWritten(DIARY, BLANK, signed));
		assertTrue(BookRules.isWritten(SIGNED, DIARY, signed));
		assertTrue(BookRules.isWritten(new Book("written_book", "The Mine", "Old Bob", DIARY.pages()), DIARY, signed), "with the text that it had");
	}

	@Test
	void theReplyTellsWhatTheServerHas() {
		assertEquals("OK book=writable_book n=2 pages=1", BookRules.written(List.of(SIGNED, DIARY), 1, List.of("Day 1")).text());
		assertEquals("OK book=written_book n=1 title=\"The Mine\" by=Old_Bob pages=1 altered=true", BookRules.written(List.of(SIGNED, DIARY), 0, TEXT).text());
	}
}
