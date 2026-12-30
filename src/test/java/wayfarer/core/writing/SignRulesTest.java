package wayfarer.core.writing;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.NextStep;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SignRulesTest {
	private static final List<String> EMPTY = List.of("", " ", "", "");
	private static final List<String> OLD = List.of("Old", "", "", "");
	private static final List<String> NEW = List.of("Keep", "out", "", "");

	private static SignSide front(List<String> lines) {
		return new SignSide("front", "s", lines, true);
	}

	private static SignSide back(List<String> lines) {
		return new SignSide("back", "n", lines, true);
	}

	private static SignView sign(String facing, SignSide... sides) {
		return new SignView("oak_sign", "1,2,3", false, facing, List.of(sides));
	}

	private static WriteOrder order(String side, boolean replace) {
		return new WriteOrder(new ReadTarget(1, 2, 3, null, null), "Keep\nout", side, null, replace);
	}

	private static String answer(SignView sign, String side, boolean replace) {
		return SignRules.answer(sign, order(side, replace), NEW).text();
	}

	@Test
	void theSideIsTheOneThatThePlayerStandsBefore() {
		SignView sign = sign("back", front(OLD), back(EMPTY));
		assertEquals("back", SignRules.side(sign, order(null, false)));
		assertNull(SignRules.answer(sign, order(null, false), NEW));
		assertNull(SignRules.answer(sign, order("back", false), NEW));
	}

	@Test
	void theOtherSideIsOutOfReach() {
		assertEquals("ERR CANNOT_REACH | the front of the oak_sign at 1,2,3 faces s, and you do not stand before it | hint=" + NextStep.from("a place to the s of it"),
			answer(sign("back", front(EMPTY), back(EMPTY)), "front", false));
	}

	@Test
	void aSignOnAWallHasOnlyAFront() {
		SignView behind = sign("back", front(EMPTY));
		assertEquals("front", SignRules.side(behind, order(null, false)));
		assertEquals("ERR CANNOT_REACH | the front of the oak_sign at 1,2,3 faces s, and you do not stand before it | hint=" + NextStep.from("a place to the s of it"),
			answer(behind, null, false));
		assertEquals("ERR NOT_ALLOWED | nobody can see the back of the oak_sign at 1,2,3, which is flat on a wall | hint=leave out side to write on its front",
			answer(sign("front", front(EMPTY)), "back", false));
	}

	@Test
	void aTextIsOnlyReplacedWhenTheAiSaysSo() {
		SignView sign = sign("front", front(OLD), back(EMPTY));
		assertEquals("ERR NOT_ALLOWED | the front of the oak_sign at 1,2,3 has a text already"
			+ " | hint=call read_text to read it; when you have written it yourself, or the user wants it changed, call write_text again with replace=true, otherwise place another sign with place_block, and write on that", answer(sign, null, false));
		assertNull(SignRules.answer(sign, order(null, true), NEW));
	}

	@Test
	void aTextThatIsThereAlreadyIsNotWrittenAgain() {
		String reply = "OK sign=oak_sign pos=1,2,3 side=front already=true text=\"Keep / out\"";
		assertEquals(reply, answer(sign("front", front(NEW), back(EMPTY)), null, false));
		// Also where the player could not write it.
		assertEquals(reply, SignRules.answer(new SignView("oak_sign", "1,2,3", true, "back", List.of(front(NEW), back(EMPTY))), order("front", false), NEW).text());
	}

	@Test
	void nobodyWritesOnAWaxedSign() {
		SignView waxed = new SignView("oak_sign", "1,2,3", true, "front", List.of(front(EMPTY), back(EMPTY)));
		assertEquals("ERR NOT_ALLOWED | the oak_sign at 1,2,3 is waxed, so nobody can write on it"
				+ " | hint=place another sign with place_block, and write on that", answer(waxed, null, true));
	}

	@Test
	void whatOnlyCommandsMakeStays() {
		SignView sign = sign("front", new SignSide("front", "s", OLD, false), back(EMPTY));
		assertEquals("ERR NOT_ALLOWED | the front of the oak_sign at 1,2,3 has a text that only commands can change"
				+ " | hint=place another sign with place_block, and write on that",
			answer(sign, null, true));
	}

	@Test
	void theReplyTellsWhatTheServerHas() {
		assertEquals("OK sign=oak_sign pos=1,2,3 side=back text=\"Keep / out\"",
			SignRules.written(sign("back", front(OLD), back(NEW)), "back", NEW).text());
		assertEquals("OK sign=oak_sign pos=1,2,3 side=back altered=true text=\"Old\"",
			SignRules.written(sign("back", front(EMPTY), back(OLD)), "back", NEW).text());
	}
}
