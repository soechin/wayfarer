package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.hud.LanguageFile;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HudLineTest {
	private final Control control = new Control();

	private String text(boolean running, boolean fighting, Phrase doing, String pauseKey) {
		Phrase text = HudLine.text(running, control, fighting, doing, pauseKey);
		return text == null ? null : LanguageFile.ENGLISH.text(text);
	}

	@Test
	void offWhenTheServerDidNotStart() {
		control.togglePause();
		assertEquals("AI: off", text(false, false, null, "B"));
	}

	@Test
	void nothingWhileTheAiDoesNotPlay() {
		assertNull(text(true, false, null, "B"), "before the first call");
		call("goto");
		for (int i = 0; i < Playing.LONGEST_THOUGHT; i++) control.playing().tick(false);
		assertNull(text(true, false, null, "B"), "long after the last one");
	}

	@Test
	void anAiThatListensIsShownFromItsFirstCallOn() {
		control.playing().listens(true);
		assertNull(text(true, false, null, "B"), "before the first call");
		assertEquals("AI: walking to 1,2,3 (4/9)", text(true, false, new Phrase("walking to 1,2,3 (4/9)"), "B"));
		call("goto");
		for (int i = 0; i < Playing.LONGEST_THOUGHT; i++) control.playing().tick(false);
		assertEquals("AI: walk there", text(true, false, null, "B"), "long after the last one");
	}

	@Test
	void showsTheLastToolWhileTheAiThinks() {
		call("get_surroundings");
		assertEquals("AI: look around", text(true, false, null, "B"));
	}

	@Test
	void showsWhatThePlayerDoes() {
		call("goto");
		assertEquals("AI: walking to 1,2,3 (4/9)", text(true, false, new Phrase("walking to 1,2,3 (4/9)"), "B"));
	}

	@Test
	void whatHasJustHappenedComesBeforeWhatThePlayerDoes() {
		control.notice().warn(new Phrase("about to break"));
		assertNull(text(true, false, null, "B"), "while the AI does not play");
		call("goto");
		assertEquals("AI: about to break", text(true, false, null, "B"));
		assertEquals("AI: about to break", text(true, false, new Phrase("walking to 1,2,3 (4/9)"), "B"));
		assertEquals("AI: fighting off zombie (B to stop)", text(true, true, new Phrase("fighting off zombie"), "B"), "but not before a fight");
	}

	@Test
	void aWarningComesBeforeAFailure() {
		call("goto");
		control.notice().failed("goto", ErrorCode.NO_PATH);
		assertEquals("AI: could not walk there: no way found", text(true, false, new Phrase("walking to 1,2,3 (4/9)"), "B"));
		control.notice().warn(new Phrase("about to break"));
		assertEquals("AI: about to break", text(true, false, null, "B"));
	}

	@Test
	void theNextCallTakesThePlaceOfAFailureAtOnce() {
		call("goto");
		control.notice().failed("goto", ErrorCode.NO_PATH);
		control.admit("get_surroundings");
		assertEquals("AI: look around", text(true, false, null, "B"));
	}

	@Test
	void aNoticeHasRoomOnlyWhenTheLineShowsIt() {
		control.notice().warn(new Phrase("about to break"));
		expectWarning(false, false, "while the AI does not play");
		call("goto");
		expectWarning(true, false, "while the AI plays");
		expectWarning(false, true, "in a fight");
		control.togglePause();
		expectWarning(false, false, "in a pause");
	}

	@Test
	void aWarningFromRightBeforeAFightIsSeenAfterIt() {
		call("goto");
		control.notice().warn(new Phrase("about to break"));
		for (int i = 0; i <= Notice.WARNING; i++) HudLine.tick(control, true, false);
		control.togglePause();
		for (int i = 0; i <= Notice.WARNING; i++) HudLine.tick(control, false, false);
		control.togglePause();
		for (int i = 0; i < Notice.WARNING; i++) {
			expectWarning(true, false, "tick " + i + " after the fight and the pause");
			HudLine.tick(control, false, false);
		}
		assertEquals("AI: walk there", text(true, false, null, "B"));
	}

	@Test
	void aFailureFromRightBeforeAFightOrAPauseIsNotSeenAfterIt() {
		call("goto");
		control.notice().failed("goto", ErrorCode.NO_PATH);
		HudLine.tick(control, true, false);
		assertEquals("AI: walk there", text(true, false, null, "B"), "after a fight");
		control.notice().failed("goto", ErrorCode.NO_PATH);
		control.togglePause();
		HudLine.tick(control, false, false);
		control.togglePause();
		assertEquals("AI: walk there", text(true, false, null, "B"), "after a pause");
	}

	private List<String> lines(boolean running, boolean fighting) {
		return HudLine.lines(running, control, fighting, fighting ? new Phrase("fighting off zombie") : null, "B").stream().map(LanguageFile.ENGLISH::text).toList();
	}

	@Test
	void aMoveTakesThePlaceOfWhatThePlayerDoesForAMoment() {
		call("goto");
		Phrase walking = new Phrase("walking to 1,2,3");
		Phrase fight = new Phrase("fighting off zombie");
		control.moves(new Phrase("stepping aside"));
		assertEquals("AI: stepping aside", text(true, false, walking, "B"));
		assertEquals("AI: stepping aside", text(true, false, null, "B"), "while the AI thinks");
		assertEquals("AI: stepping aside (B to stop)", text(true, true, fight, "B"));
		for (int i = 0; i < LastMove.SHOWN; i++) HudLine.tick(control, true, true);
		assertEquals("AI: fighting off zombie (B to stop)", text(true, true, fight, "B"));
		assertEquals("AI: walking to 1,2,3", text(true, false, walking, "B"));
	}

	@Test
	void ofAMoveAndAFailureTheLaterOneIsShown() {
		call("goto");
		control.moves(new Phrase("stepping aside"));
		control.notice().failed("goto", ErrorCode.NO_PATH);
		assertEquals("AI: could not walk there: no way found", text(true, false, null, "B"));
		control.moves(new Phrase("stepping aside"));
		assertEquals("AI: stepping aside", text(true, false, null, "B"));
	}

	@Test
	void aWarningComesBeforeAMove() {
		call("goto");
		control.notice().warn(new Phrase("about to break"));
		control.moves(new Phrase("stepping aside"));
		assertEquals("AI: about to break", text(true, false, null, "B"));
	}

	@Test
	void whatThePlayerHasPickedUpIsBelowTheLine() {
		call("goto");
		assertEquals(List.of("AI: walk there"), lines(true, false), "nothing yet");
		control.loot().add(new Phrase("stone"), 2);
		assertEquals(List.of("AI: walk there", "Picked up: stone ×2"), lines(true, false));
		assertEquals(List.of("AI: fighting off zombie (B to stop)", "Picked up: stone ×2"), lines(true, true));
	}

	@Test
	void whatAPlayerHasPickedUpWhoPlaysAloneIsNotShown() {
		control.playing().listens(true);
		control.loot().add(new Phrase("stone"), 2);
		assertEquals(List.of(), lines(true, false), "before the first call");
		call("goto");
		control.togglePause();
		assertEquals(List.of("AI: paused (B to resume)"), lines(true, false));
		HudLine.tick(control, false, false);
		control.togglePause();
		assertEquals(List.of("AI: walk there"), lines(true, false), "what came before the end of a pause");
	}

	@Test
	void whatComesInAFightStaysUntilAfterIt() {
		call("goto");
		control.loot().add(new Phrase("stone"), 2);
		for (int i = 0; i <= Loot.SHOWN; i++) HudLine.tick(control, true, false);
		for (int i = 0; i <= Loot.SHOWN; i++) HudLine.tick(control, false, true);
		for (int i = 0; i < Loot.SHOWN; i++) {
			assertEquals(List.of("AI: walk there", "Picked up: stone ×2"), lines(true, false), "tick " + i + " after the fights");
			HudLine.tick(control, false, false);
		}
		assertEquals(List.of("AI: walk there"), lines(true, false));
	}

	private void expectWarning(boolean shown, boolean fighting, String when) {
		assertEquals(shown, HudLine.showsNotice(control, fighting), when);
		assertEquals(shown, "AI: about to break".equals(text(true, fighting, fighting ? new Phrase("fighting off zombie") : null, "B")), "the line " + when);
	}

	@Test
	void pausedNamesTheKeyToResume() {
		control.togglePause();
		assertEquals("AI: paused (K to resume)", text(true, false, null, "K"));
	}

	@Test
	void aFightNamesTheMobsAndTheKeyToStop() {
		call("make_path");
		assertEquals("AI: fighting off zombie (K to stop)", text(true, true, new Phrase("fighting off zombie"), "K"));
	}

	@Test
	void pausedComesBeforeAFight() {
		control.togglePause();
		assertEquals("AI: paused (B to resume)", text(true, true, new Phrase("fighting off zombie"), "B"));
	}

	/** The AI calls the tool, and the game goes on for a tick. */
	private void call(String tool) {
		control.admit(tool);
		control.playing().tick(false);
	}
}
