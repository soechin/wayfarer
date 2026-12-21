package wayfarer.core.control;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HudLineTest {
	private final Control control = new Control();

	@Test
	void offWhenTheServerDidNotStart() {
		control.togglePause();
		assertEquals("AI: off", HudLine.text(false, control, "B"));
	}

	@Test
	void readyBeforeTheFirstCall() {
		assertEquals("AI: ready (B to pause)", HudLine.text(true, control, "B"));
	}

	@Test
	void showsTheLastTool() {
		control.admit("look");
		assertEquals("AI: look (B to pause)", HudLine.text(true, control, "B"));
	}

	@Test
	void pausedNamesTheKeyToResume() {
		control.togglePause();
		assertEquals("AI: paused (K to resume)", HudLine.text(true, control, "K"));
	}
}
