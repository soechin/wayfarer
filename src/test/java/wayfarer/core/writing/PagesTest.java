package wayfarer.core.writing;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PagesTest {
	/** Three lines to a page, and a line ends after four characters or a line break. */
	private static Pages.Layout of(String text) {
		return Pages.of(text, 3, part -> {
			List<Integer> starts = new ArrayList<>();
			int end;
			for (int from = 0; from < part.length(); from = end) {
				starts.add(from);
				int found = part.indexOf('\n', from);
				end = Math.min(from + 4, found < 0 ? part.length() : found + 1);
			}
			return starts;
		});
	}

	private static void check(List<String> expected, String text) {
		Pages.Layout layout = of(text);
		assertNull(layout.refused());
		assertEquals(expected, layout.pages());
	}

	private static void refused(String expected, Pages.Layout layout) {
		assertEquals("ERR INVALID_ARGUMENT | " + expected, layout.refused().text());
	}

	@Test
	void aShortTextIsOnePage() {
		check(List.of("a\n\nb"), "a\n\nb");
	}

	@Test
	void theTextGoesOnWhereThePageIsFull() {
		check(List.of("aaaabbbbcccc", "dddde"), "aaaabbbbccccdddde");
		check(List.of("aaaabbbbcccc"), "aaaabbbbcccc");
	}

	@Test
	void emptyLinesAtTheTopAndAtTheBottomAreLeftOut() {
		check(List.of("a\nb", "c"), "\na\nb\n\n \nc\n\n");
	}

	@Test
	void threeDashesBeginAPage() {
		check(List.of("a", "b", "c --- d", "----"), "a\n---\nb\n --- \n---\nc --- d\n---\n----");
	}

	@Test
	void aTextWithoutAnythingIsRefused() {
		refused("there is nothing to write on any page | hint=give text", of("---\n\n---"));
	}

	@Test
	void aBookHasAHundredPages() {
		assertEquals(100, of("a\n---\n".repeat(100)).pages().size());
		refused("the text takes 101 pages, and a book has 100 | hint=shorten it, or write the rest in another book", of("a\n---\n".repeat(101)));
	}

	@Test
	void aPageThatTheServerDoesNotTakeIsRefused() {
		// Letters without a width of their own, so that they stay on one line.
		assertNull(Pages.of("x".repeat(Pages.MAX_LENGTH), 3, _ -> List.of(0)).refused());
		refused("a page has more than 1024 characters | hint=shorten it", Pages.of("x".repeat(Pages.MAX_LENGTH + 1), 3, _ -> List.of(0)));
	}
}
