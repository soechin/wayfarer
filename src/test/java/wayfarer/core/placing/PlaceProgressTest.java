package wayfarer.core.placing;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.placing.PlaceProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceProgressTest {
	/** The number of the change that the click sends. */
	private static final int SENT = 7;

	private final PlaceProgress progress = new PlaceProgress();

	@Test
	void aBlockIsPlacedOnceTheServerConfirmsIt() {
		assertEquals(State.PLACING, progress.tick(false, false, SENT - 1, SENT - 1));
		assertTrue(progress.placing());
		assertEquals(State.CONFIRMING, progress.tick(true, true, SENT, SENT - 1));
		assertFalse(progress.placing());
		assertEquals(State.PLACED, progress.tick(false, true, SENT, SENT));
	}

	@Test
	void laterChangesDoNotDelayTheConfirmation() {
		progress.tick(true, true, SENT, SENT - 1);
		assertEquals(State.PLACED, progress.tick(false, true, SENT + 1, SENT));
	}

	@Test
	void aPlaceThatCannotBeClickedEndsIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.PLACING, progress.tick(false, false, 0, 0));
		assertEquals(State.BLOCKED, progress.tick(false, false, 0, 0));
	}

	@Test
	void aBlockTheServerTakesBackIsNotPlaced() {
		progress.tick(true, true, SENT, SENT - 1);
		assertEquals(State.TAKEN_BACK, progress.tick(false, false, SENT, SENT));
	}

	@Test
	void aServerMayTakeTheBlockBackBeforeTheNextTick() {
		assertEquals(State.TAKEN_BACK, progress.tick(true, false, SENT, SENT));
	}

	@Test
	void aServerThatDoesNotAnswerEndsIt() {
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.CONFIRMING, progress.tick(true, true, SENT, SENT - 1));
		assertEquals(State.UNCONFIRMED, progress.tick(true, true, SENT, SENT - 1));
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
		assertEquals(PlaceProgress.MAX_TICKS, ticks);
	}
}
