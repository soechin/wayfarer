package wayfarer.core.writing;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinesTest {
	/** With every character six pixels wide, so that ten fit. */
	private static Lines.Layout onSign(String text) {
		return Lines.onSign(text, 60, line -> 6 * line.codePointCount(0, line.length()));
	}

	private static void check(List<String> expected, String text) {
		Lines.Layout layout = onSign(text);
		assertNull(layout.refused());
		assertEquals(expected, layout.lines());
	}

	@Test
	void eachLineOfTheTextIsOneOfTheSign() {
		check(List.of("Keep out", "", "of here", ""), " Keep out \n\nof here");
	}

	@Test
	void aLineThatIsTooWideGoesOnAfterASpace() {
		check(List.of("exactly 10", "", "", ""), "exactly 10");
		check(List.of("Keep out", "of the old", "mine", ""), "Keep out  of the old mine");
	}

	@Test
	void aWordThatIsTooWideIsBroken() {
		check(List.of("abcdefghij", "klm no", "", ""), "abcdefghijklm no");
		// Letters that take two characters in Java stay whole.
		String rare = "\uD842\uDFB7";
		check(List.of(rare.repeat(10), rare, "", ""), rare.repeat(11));
	}

	@Test
	void aLetterThatIsWiderThanTheSignStillGetsALine() {
		assertEquals(List.of("a", "b", "", ""), Lines.onSign("ab", 5, line -> 6 * line.length()).lines());
	}

	@Test
	void moreThanFourLinesAreRefused() {
		assertNull(onSign("a\nb\nc\nd").refused());
		assertEquals("ERR INVALID_ARGUMENT | the text takes 5 lines, and a sign has 4, each with room for about 10 letters"
			+ " | hint=shorten it, or write the rest on another sign", onSign("a\nb\nc\nd\ne").refused().text());
		assertTrue(onSign("aaaaaaaa bbbbbbbb cccccccc dddddddd eee").refused().text().contains("takes 5 lines"));
	}

	@Test
	void aLineThatTheServerDoesNotTakeIsRefused() {
		// Letters without a width of their own.
		assertNull(Lines.onSign("x".repeat(Lines.MAX_LENGTH), 60, _ -> 0).refused());
		assertEquals("ERR INVALID_ARGUMENT | a line has more than 384 characters | hint=shorten it",
			Lines.onSign("x".repeat(Lines.MAX_LENGTH + 1), 60, _ -> 0).refused().text());
	}
}
