package wayfarer.core.control;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HudLineTest {
	private final Control control = new Control();

	@Test
	void offWhenTheServerDidNotStart() {
		control.togglePause();
		assertEquals("AI: off", HudLine.text(false, control, null, null, "B"));
	}

	@Test
	void nothingWhileTheAiDoesNotPlay() {
		assertNull(HudLine.text(true, control, null, null, "B"), "before the first call");
		call("goto");
		for (int i = 0; i < Playing.LONGEST_THOUGHT; i++) control.playing().tick(false);
		assertNull(HudLine.text(true, control, null, null, "B"), "long after the last one");
	}

	@Test
	void showsTheLastToolWhileTheAiThinks() {
		call("get_surroundings");
		assertEquals("AI: get_surroundings", HudLine.text(true, control, null, null, "B"));
	}

	@Test
	void showsWhatThePlayerDoes() {
		call("goto");
		assertEquals("AI: walking to 1,2,3 (4/9)", HudLine.text(true, control, null, "walking to 1,2,3 (4/9)", "B"));
	}

	@Test
	void whatHasJustHappenedComesBeforeWhatThePlayerDoes() {
		control.notice().tell("goto failed: no way");
		assertNull(HudLine.text(true, control, null, null, "B"), "while the AI does not play");
		call("goto");
		assertEquals("AI: goto failed: no way", HudLine.text(true, control, null, null, "B"));
		assertEquals("AI: goto failed: no way", HudLine.text(true, control, null, "walking to 1,2,3 (4/9)", "B"));
		assertEquals("AI: fighting off zombie (B to stop)", HudLine.text(true, control, "zombie", "fighting off zombie", "B"), "but not before a fight");
	}

	@Test
	void pausedNamesTheKeyToResume() {
		control.togglePause();
		assertEquals("AI: paused (K to resume)", HudLine.text(true, control, null, null, "K"));
	}

	@Test
	void aFightNamesTheMobsAndTheKeyToStop() {
		call("make_path");
		assertEquals("AI: fighting off zombie (K to stop)", HudLine.text(true, control, "zombie", "fighting off zombie", "K"));
	}

	@Test
	void pausedComesBeforeAFight() {
		control.togglePause();
		assertEquals("AI: paused (B to resume)", HudLine.text(true, control, "zombie", "fighting off zombie", "B"));
	}

	/** The AI calls the tool, and the game goes on for a tick. */
	private void call(String tool) {
		control.admit(tool);
		control.playing().tick(false);
	}
}
