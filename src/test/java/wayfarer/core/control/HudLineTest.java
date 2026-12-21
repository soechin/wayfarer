package wayfarer.core.control;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HudLineTest {
	private final Control control = new Control();

	@Test
	void offWhenTheServerDidNotStart() {
		control.togglePause();
		assertEquals("Wayfarer: off", HudLine.text(false, control, "B"));
	}

	@Test
	void readyBeforeTheFirstCall() {
		assertEquals("Wayfarer: ready (B to pause)", HudLine.text(true, control, "B"));
	}

	@Test
	void showsTheLastTool() {
		control.admit("look");
		assertEquals("Wayfarer: look (B to pause)", HudLine.text(true, control, "B"));
	}

	@Test
	void pausedNamesTheKeyToResume() {
		control.togglePause();
		assertEquals("Wayfarer: paused (K to resume)", HudLine.text(true, control, "K"));
	}
}
