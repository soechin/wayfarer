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
		assertEquals(State.STARTING, progress.tick(false, false));
		assertEquals(State.EATING, progress.tick(true, false));
		assertEquals(State.EATING, progress.tick(true, false));
		assertEquals(State.EATEN, progress.tick(false, true));
	}

	@Test
	void theRestOfTheAnswerIsWaitedFor() {
		eat();
		assertEquals(State.EATEN, progress.tick(false, true));
		assertEquals(State.DONE, progress.tick(false, true));
	}

	@Test
	void findingMoreOfItMeanwhileDoesNotMatter() {
		eat();
		progress.tick(false, false);
		assertEquals(State.DONE, progress.tick(false, false));
	}

	@Test
	void whatIsGoneBeforeTheFirstBiteIsNotEaten() {
		progress.tick(false, false);
		assertEquals(State.STARTING, progress.tick(false, true));
	}

	@Test
	void whatIsGoneWhileThePlayerStillEatsIsNotEaten() {
		progress.tick(true, false);
		assertEquals(State.EATING, progress.tick(true, true));
	}

	@Test
	void thePlayerMaySeemToStopForAMoment() {
		progress.tick(true, false);
		assertEquals(State.EATING, progress.tick(false, false));
		assertEquals(State.EATEN, progress.tick(false, true));
	}

	@Test
	void aPlayerWhoStopsEndsIt() {
		progress.tick(true, false);
		for (int i = 0; i < WaitLimits.SECOND; i++) assertEquals(State.EATING, progress.tick(false, false));
		assertEquals(State.STOPPED, progress.tick(false, false));
	}

	@Test
	void aPlayerWhoCannotStartEndsIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.STARTING, progress.tick(false, false));
		assertEquals(State.BLOCKED, progress.tick(false, false));
	}

	@Test
	void aServerThatDoesNotConfirmItEndsIt() {
		for (int i = 0; i < TICKS + WaitLimits.UNCONFIRMED; i++) assertEquals(State.EATING, progress.tick(true, false));
		assertEquals(State.UNCONFIRMED, progress.tick(true, false));
	}

	@Test
	void knowsWhetherThePlayerIsEating() {
		progress.tick(false, false);
		assertFalse(progress.eating());
		progress.tick(true, false);
		assertTrue(progress.eating());
		progress.tick(false, true);
		assertFalse(progress.eating());
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 1;
		for (int i = 0; i < WaitLimits.BLOCKED; i++, ticks++) progress.tick(false, false);
		for (int i = 0; i < TICKS + WaitLimits.UNCONFIRMED; i++, ticks++) progress.tick(true, false);
		while (progress.tick(false, true) != State.DONE) ticks++;
		assertEquals(progress.maxTicks(), ticks);
	}

	/** Until it is eaten. */
	private void eat() {
		progress.tick(true, false);
		assertEquals(State.EATEN, progress.tick(false, true));
	}
}
