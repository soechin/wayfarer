package wayfarer.core.writing;

import org.junit.jupiter.api.Test;

import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WriteOrderTest {
	private static final ReadTarget SIGN = new ReadTarget(1, 2, 3, null, null);
	private static final ReadTarget BOOK = new ReadTarget(null, null, null, null, null);
	private static final UnaryOperator<String> ALLOWED = text -> text.replace("\u00A7", "");

	private static void refused(String expected, WriteOrder order) {
		assertEquals("ERR INVALID_ARGUMENT | " + expected, order.refusal(ALLOWED).text());
	}

	@Test
	void theSideIsFrontOrBackOrLeftOut() {
		for (String side : new String[] {"front", "back", null}) assertNull(new WriteOrder(SIGN, "a", side, null, false).refusal(ALLOWED), side);
		refused("side must be front or back", new WriteOrder(SIGN, "a", "north", null, false));
	}

	@Test
	void aSignNeedsATextAndHasNoTitle() {
		refused("missing text", new WriteOrder(SIGN, null, null, null, false));
		refused("a sign has no title | hint=leave title out, or leave x, y and z out to write in a book", new WriteOrder(SIGN, "a", null, "b", false));
	}

	@Test
	void aBookNeedsATextOrATitleAndHasNoSide() {
		assertNull(new WriteOrder(BOOK, "a", null, null, false).refusal(ALLOWED));
		assertNull(new WriteOrder(BOOK, null, null, "a", false).refusal(ALLOWED));
		refused("missing text | hint=give text, or a title to sign a book as it is", new WriteOrder(BOOK, null, null, null, false));
		refused("a book has no side | hint=leave side out, or give x, y and z to write on a sign", new WriteOrder(BOOK, "a", "front", null, false));
	}

	@Test
	void aTitleThatNoPlayerCanTypeIsRefused() {
		assertNull(new WriteOrder(BOOK, "a", null, "123456789012345", false).refusal(ALLOWED));
		refused("the title has 16 characters, and there is room for 15 | hint=shorten it", new WriteOrder(BOOK, "a", null, "1234567890123456", false));
	}

	@Test
	void whereItIsComesFirst() {
		refused("a position needs x, y and z | hint=give all three for a sign or a lectern, or none of them for a book that you carry",
			new WriteOrder(new ReadTarget(1, null, null, null, null), null, null, null, false));
	}

	@Test
	void lineBreaksAndTabsAreAsTheGameTakesThem() {
		WriteOrder order = new WriteOrder(BOOK, "a\r\nb\rc\td", null, "e\nf\tg", false);
		assertEquals("a\nb\nc d", order.text());
		assertEquals("e f g", order.title());
	}

	@Test
	void aCharacterThatTheGameDoesNotAllowIsRefused() {
		String reply = "the text has a character that the game does not allow in one | hint=leave out \u00A7 and control characters";
		refused(reply, new WriteOrder(SIGN, "a\u00A7cb", null, null, false));
		refused(reply, new WriteOrder(BOOK, "a", null, "\u00A7cb", false));
	}
}
