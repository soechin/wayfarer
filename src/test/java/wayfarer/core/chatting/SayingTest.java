package wayfarer.core.chatting;

import org.junit.jupiter.api.Test;

import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SayingTest {
	private static final UnaryOperator<String> ALLOWED = text -> text.replace("\u00a7", "");

	@Test
	void aTextIsOneLine() {
		assertEquals("[AI] I am at 12 64 -5", new Saying(" I am at\n12  64\t-5\r\n").text());
	}

	@Test
	void theMarkStandsBeforeItOnce() {
		assertEquals("[AI] hello", new Saying("hello").text());
		assertEquals("[AI] hello", new Saying("[AI] hello").text());
		assertEquals("[AI] hello", new Saying(" [AI]hello").text());
		assertEquals("[AI] I am [AI]", new Saying("I am [AI]").text());
	}

	@Test
	void whatFitsCanBeSaid() {
		assertEquals(256, new Saying("x".repeat(Saying.MAX_LENGTH)).text().length());
		assertNull(new Saying("x".repeat(Saying.MAX_LENGTH)).refusal(ALLOWED));
		assertNull(new Saying("我在 12 64 -5，1/2 完成").refusal(ALLOWED));
	}

	@Test
	void whatIsTooLongIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | the text has 252 characters, and a message has room for 251 | hint=shorten it, or say the rest with another call",
			new Saying("x".repeat(Saying.MAX_LENGTH + 1)).refusal(ALLOWED).text());
	}

	@Test
	void aCommandIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | the text begins with / as a command does, and say only talks | hint=begin it with another character",
			new Saying(" /kill").refusal(ALLOWED).text());
	}

	@Test
	void aCharacterThatTheGameDoesNotTakeIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | the text has a character that the game does not allow in one | hint=leave out \u00a7 and control characters",
			new Saying("\u00a7cred").refusal(ALLOWED).text());
	}

	@Test
	void nothingCanBeSaidOutsideAWorldOrWithTheChatTurnedOff() {
		assertNull(Saying.refusal(true, true));
		assertEquals("ERR NOT_IN_WORLD | not in a world | hint=ask the user to open a world, then call get_status", Saying.refusal(false, true).text());
		assertEquals("ERR NOT_ALLOWED | the chat is turned off in the options of the game or for the account of the user | hint=tell the user that, and go on without it",
			Saying.refusal(true, false).text());
	}

	@Test
	void twoMessagesAreASecondApart() {
		assertEquals(1_000, Saying.waitMs(0));
		assertEquals(1, Saying.waitMs(999));
		assertEquals(0, Saying.waitMs(1_000));
		assertEquals(0, Saying.waitMs(60_000));
	}

	@Test
	void theReplyHasWhatWasSaid() {
		assertEquals("OK said=\"[AI] the 'old' mine\"", new Saying("the \"old\" mine").said().text());
		assertEquals("ERR NOT_SAID | the server has not shown the message in the chat for 5 seconds | hint=tell the user that the other players may not have read it, and go on",
			Saying.notShown(5).text());
	}
}
