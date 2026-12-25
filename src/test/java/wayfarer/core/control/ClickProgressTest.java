package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.ClickProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClickProgressTest {
	/** The number of the change that the click sends. */
	private static final int SENT = 7;

	private final ClickProgress progress = new ClickProgress();

	@Test
	void aBlockHasChangedOnceTheServerConfirmsIt() {
		assertEquals(State.CLICKING, progress.tick(false, false, SENT - 1, SENT - 1));
		assertTrue(progress.clicking());
		assertEquals(State.CONFIRMING, progress.tick(true, true, SENT, SENT - 1));
		assertFalse(progress.clicking());
		assertEquals(State.DONE, progress.tick(false, true, SENT, SENT));
	}

	@Test
	void laterChangesDoNotDelayTheConfirmation() {
		progress.tick(true, true, SENT, SENT - 1);
		assertEquals(State.DONE, progress.tick(false, true, SENT + 1, SENT));
	}

	@Test
	void aBlockThatCannotBeClickedEndsIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.CLICKING, progress.tick(false, false, 0, 0));
		assertEquals(State.BLOCKED, progress.tick(false, false, 0, 0));
	}

	@Test
	void aChangeTheServerTakesBackIsNone() {
		progress.tick(true, true, SENT, SENT - 1);
		assertEquals(State.TAKEN_BACK, progress.tick(false, false, SENT, SENT));
	}

	@Test
	void aServerMayTakeTheChangeBackBeforeTheNextTick() {
		assertEquals(State.TAKEN_BACK, progress.tick(true, false, SENT, SENT));
	}

	@Test
	void aServerThatDoesNotAnswerEndsIt() {
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.CONFIRMING, progress.tick(true, true, SENT, SENT - 1));
		assertEquals(State.UNCONFIRMED, progress.tick(true, true, SENT, SENT - 1));
	}

	/** When the player pauses the AI, for example. */
	@Test
	void anEarlyEndTellsOfAClickWithoutAnAnswer() {
		for (State state : State.values()) {
			String told = switch (state) {
				case CONFIRMING, UNCONFIRMED -> "placing dirt, after a click that the server had not confirmed yet";
				case CLICKING, DONE, BLOCKED, TAKEN_BACK -> "placing dirt";
			};
			assertEquals(told, ClickProgress.soFar("placing dirt", state));
		}
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 0;
		for (; ticks < WaitLimits.BLOCKED; ticks++) progress.tick(false, false, SENT - 1, SENT - 1);
		State state;
		do {
			state = progress.tick(true, true, SENT, SENT - 1);
			ticks++;
		} while (state == State.CONFIRMING);
		assertEquals(ClickProgress.MAX_TICKS, ticks);
	}
}
