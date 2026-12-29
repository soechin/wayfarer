package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.hud.LanguageFile;
import wayfarer.core.hud.Phrase;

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
		control.notice().tell(new Phrase("could not walk there"));
		assertNull(text(true, false, null, "B"), "while the AI does not play");
		call("goto");
		assertEquals("AI: could not walk there", text(true, false, null, "B"));
		assertEquals("AI: could not walk there", text(true, false, new Phrase("walking to 1,2,3 (4/9)"), "B"));
		assertEquals("AI: fighting off zombie (B to stop)", text(true, true, new Phrase("fighting off zombie"), "B"), "but not before a fight");
	}

	@Test
	void aNoticeHasRoomOnlyWhenTheLineShowsIt() {
		control.notice().tell(new Phrase("about to break"));
		expectNotice(false, false, "while the AI does not play");
		call("goto");
		expectNotice(true, false, "while the AI plays");
		expectNotice(false, true, "in a fight");
		control.togglePause();
		expectNotice(false, false, "in a pause");
	}

	@Test
	void aNoticeFromRightBeforeAFightIsSeenAfterIt() {
		call("goto");
		control.notice().tell(new Phrase("about to break"));
		for (int i = 0; i <= Notice.SHOWN; i++) HudLine.tick(control, true);
		control.togglePause();
		for (int i = 0; i <= Notice.SHOWN; i++) HudLine.tick(control, false);
		control.togglePause();
		for (int i = 0; i < Notice.SHOWN; i++) {
			expectNotice(true, false, "tick " + i + " after the fight and the pause");
			HudLine.tick(control, false);
		}
		assertEquals("AI: walk there", text(true, false, null, "B"));
	}

	private void expectNotice(boolean shown, boolean fighting, String when) {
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
