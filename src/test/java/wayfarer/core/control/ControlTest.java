package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.ErrorCode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlTest {
	private final Control control = new Control();

	@Test
	void everyToolRunsUntilPaused() {
		assertFalse(control.paused());
		assertNull(control.admit("surroundings"));
		assertNull(control.admit("status"));
	}

	@Test
	void pausedAllowsOnlyStatus() {
		control.togglePause();
		assertTrue(control.paused());
		assertNull(control.admit("status"));
		var refused = control.admit("surroundings");
		assertEquals(ErrorCode.PAUSED, refused.code());
		assertEquals("ERR PAUSED | the player paused the AI | hint=wait, and call status to see when you are resumed",
			refused.text());
	}

	@Test
	void resumingAllowsEverythingAgain() {
		control.togglePause();
		control.togglePause();
		assertFalse(control.paused());
		assertNull(control.admit("surroundings"));
	}

	@Test
	void remembersTheLastToolThatRan() {
		assertNull(control.lastTool());
		control.admit("surroundings");
		assertEquals("surroundings", control.lastTool());
		control.togglePause();
		control.admit("surroundings");
		control.admit("status");
		assertEquals("status", control.lastTool());
	}

	@Test
	void refusedCallsAreNotTheLastTool() {
		control.admit("status");
		control.togglePause();
		control.admit("surroundings");
		assertEquals("status", control.lastTool());
	}
}
