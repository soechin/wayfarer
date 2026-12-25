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
		assertNull(control.admit("get_surroundings"));
		assertNull(control.admit("get_status"));
	}

	@Test
	void pausedAllowsOnlyStatus() {
		control.togglePause();
		assertTrue(control.paused());
		assertNull(control.admit("get_status"));
		var refused = control.admit("get_surroundings");
		assertEquals(ErrorCode.PAUSED, refused.code());
		assertEquals("ERR PAUSED | the player paused the AI | hint=call get_status until it no longer says paused=true, then go on",
			refused.text());
	}

	@Test
	void resumingAllowsEverythingAgain() {
		control.togglePause();
		control.togglePause();
		assertFalse(control.paused());
		assertNull(control.admit("get_surroundings"));
	}

	@Test
	void theAiPlaysAfterACallUnlessItIsPaused() {
		assertFalse(control.plays());
		control.admit("get_status");
		assertTrue(control.plays());
		control.togglePause();
		assertFalse(control.plays());
	}

	@Test
	void remembersTheLastToolThatRan() {
		assertNull(control.lastTool());
		control.admit("get_surroundings");
		assertEquals("get_surroundings", control.lastTool());
		control.togglePause();
		control.admit("get_surroundings");
		control.admit("get_status");
		assertEquals("get_status", control.lastTool());
	}

	@Test
	void refusedCallsAreNotTheLastTool() {
		control.admit("get_status");
		control.togglePause();
		control.admit("get_surroundings");
		assertEquals("get_status", control.lastTool());
	}
}
