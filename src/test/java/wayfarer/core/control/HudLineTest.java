package wayfarer.core.control;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HudLineTest {
	private final Control control = new Control();

	@Test
	void offWhenTheServerDidNotStart() {
		control.togglePause();
		assertEquals("AI: off", HudLine.text(false, control, null, "B"));
	}

	@Test
	void readyBeforeTheFirstCall() {
		assertEquals("AI: ready", HudLine.text(true, control, null, "B"));
	}

	@Test
	void showsTheLastTool() {
		control.admit("get_surroundings");
		assertEquals("AI: get_surroundings", HudLine.text(true, control, null, "B"));
	}

	@Test
	void pausedNamesTheKeyToResume() {
		control.togglePause();
		assertEquals("AI: paused (K to resume)", HudLine.text(true, control, null, "K"));
	}

	@Test
	void aFightNamesTheMobsAndTheKeyToStop() {
		control.admit("make_path");
		assertEquals("AI: fighting off zombie (K to stop)", HudLine.text(true, control, "zombie", "K"));
	}

	@Test
	void pausedComesBeforeAFight() {
		control.togglePause();
		assertEquals("AI: paused (B to resume)", HudLine.text(true, control, "zombie", "B"));
	}
}
