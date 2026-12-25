package wayfarer.core.eating;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.eating.EatProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EatProgressTest {
	private static final int TICKS = 32;
	private final EatProgress progress = new EatProgress(TICKS);

	@Test
	void theKeyIsHeldUntilItIsEaten() {
		assertEquals(State.STARTING, progress.tick(false, false, false));
		assertEquals(State.EATING, progress.tick(true, false, false));
		assertEquals(State.EATING, progress.tick(true, false, false));
		assertEquals(State.EATEN, progress.tick(false, true, true));
	}

	@Test
	void theRestOfTheAnswerIsWaitedFor() {
		eat();
		assertEquals(State.EATEN, progress.tick(false, true, true));
		assertEquals(State.DONE, progress.tick(false, true, true));
	}

	@Test
	void whatTheServerGivesBackIsNotEaten() {
		eat();
		assertEquals(State.EATEN, progress.tick(false, true, false));
		assertEquals(State.GIVEN_BACK, progress.tick(false, true, false));
	}

	@Test
	void whatWasEatenBeforeTheFirstBiteDoesNotCount() {
		assertEquals(State.STARTING, progress.tick(false, true, true));
	}

	@Test
	void thePlayerMaySeemToStopForAMoment() {
		progress.tick(true, false, false);
		assertEquals(State.EATING, progress.tick(false, false, false));
		assertEquals(State.EATEN, progress.tick(false, true, true));
	}

	@Test
	void aPlayerWhoStopsEndsIt() {
		progress.tick(true, false, false);
		for (int i = 0; i < WaitLimits.SECOND; i++) assertEquals(State.EATING, progress.tick(false, false, false));
		assertEquals(State.STOPPED, progress.tick(false, false, false));
	}

	@Test
	void aPlayerWhoCannotStartEndsIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.STARTING, progress.tick(false, false, false));
		assertEquals(State.BLOCKED, progress.tick(false, false, false));
	}

	@Test
	void aServerThatDoesNotConfirmItEndsIt() {
		for (int i = 0; i < TICKS + WaitLimits.UNCONFIRMED; i++) assertEquals(State.EATING, progress.tick(true, false, false));
		assertEquals(State.UNCONFIRMED, progress.tick(true, false, false));
	}

	@Test
	void knowsWhetherItIsEaten() {
		progress.tick(true, false, false);
		assertFalse(progress.eaten());
		progress.tick(false, true, true);
		assertTrue(progress.eaten());
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 1;
		for (int i = 0; i < WaitLimits.BLOCKED; i++, ticks++) progress.tick(false, false, false);
		for (int i = 0; i < TICKS + WaitLimits.UNCONFIRMED; i++, ticks++) progress.tick(true, false, false);
		while (progress.tick(false, true, true) != State.DONE) ticks++;
		assertEquals(progress.maxTicks(), ticks);
	}

	/** Until it is eaten. */
	private void eat() {
		progress.tick(true, false, false);
		assertEquals(State.EATEN, progress.tick(false, true, true));
	}
}
