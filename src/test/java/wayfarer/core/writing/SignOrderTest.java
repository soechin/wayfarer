package wayfarer.core.writing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SignOrderTest {
	@Test
	void theSideIsFrontOrBackOrLeftOut() {
		for (String side : new String[] {"front", "back", null}) assertNull(new SignOrder("a", side, false).refusal("a"), side);
		assertEquals("ERR INVALID_ARGUMENT | side must be front or back", new SignOrder("a", "north", false).refusal("a").text());
	}

	@Test
	void lineBreaksAndTabsAreAsTheGameTakesThem() {
		assertEquals("a\nb\nc d", new SignOrder("a\r\nb\rc\td", null, false).text());
	}

	@Test
	void aCharacterThatTheGameDoesNotAllowIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | the text has a character that the game does not allow in one", new SignOrder("a\u00A7cb", null, false).refusal("acb").text());
	}
}
