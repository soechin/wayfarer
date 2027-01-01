package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.ErrorCode;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlTest {
	/** Milliseconds: longer than any of these tests waits. */
	private static final long LONG = 60_000;
	/** Milliseconds: enough to see that something waits. */
	private static final long SHORT = 50;
	/** Seconds: far more than another thread needs to go on. */
	private static final long SOON = 10;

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
		assertEquals("ERR PAUSED | the user paused you | hint=call get_status until it no longer says paused=true, then go on",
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
	void theTurnOfTheAiComesWhenItIsNoLongerPaused() throws Exception {
		ReflexNews reflexes = new ReflexNews();
		reflexes.begin(Reaction.fight("zombie"));
		CompletableFuture<Void> waiting = awaitTurn(reflexes, LONG);
		// Pausing it ends the fight.
		control.togglePause();
		reflexes.over("attacked by=zombie stopped=paused");
		assertThrows(TimeoutException.class, () -> waiting.get(SHORT, TimeUnit.MILLISECONDS));
		control.togglePause();
		waiting.get(SOON, TimeUnit.SECONDS);
	}

	@Test
	void aPauseIsWaitedForNoLongerThanTheLongestTime() throws Exception {
		control.togglePause();
		awaitTurn(new ReflexNews(), SHORT).get(SOON, TimeUnit.SECONDS);
		assertTrue(control.paused());
	}

	/** Waits on another thread, as a call does. */
	private CompletableFuture<Void> awaitTurn(ReflexNews reflexes, long most) {
		return CompletableFuture.runAsync(() -> {
			try {
				control.awaitTurn(reflexes, most, new CompletableFuture<>());
			} catch (Exception e) {
				throw new AssertionError(e);
			}
		});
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
