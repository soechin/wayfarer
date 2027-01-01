package wayfarer.core.sleeping;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.sleeping.SleepProgress.State;
import wayfarer.core.sleeping.SleepRules.Refusal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SleepProgressTest {
	private final SleepProgress progress = new SleepProgress();

	@Test
	void thePlayerClicksOnTheBedAndSleepsUntilTheyAreAwake() {
		assertEquals(State.CLICKING, progress.tick(false, null, false, false));
		assertEquals(State.WAITING, progress.tick(true, null, false, false));
		assertEquals(State.WAITING, progress.tick(true, null, true, false));
		progress.tick(true, null, false, false);
		assertEquals(State.AWAKE, progress.tick(true, null, false, false));
	}

	@Test
	void theReplyWaitsUntilTheNewTimeOfDayIsKnown() {
		progress.tick(true, null, true, false);
		assertEquals(State.WAITING, progress.tick(true, null, false, false));
	}

	@Test
	void remembersThatThePlayerHasLainInBed() {
		progress.tick(true, null, false, false);
		assertFalse(progress.hasLain());
		progress.tick(true, null, true, false);
		progress.tick(true, null, false, false);
		assertTrue(progress.hasLain());
	}

	@Test
	void aRefusalEndsIt() {
		progress.tick(true, null, false, false);
		assertEquals(State.REFUSED, progress.tick(true, Refusal.MONSTERS, false, false));
	}

	@Test
	void aNightThatDoesNotPassEndsIt() {
		for (int i = 0; i < SleepProgress.NIGHT; i++) assertEquals(State.WAITING, progress.tick(true, null, true, false));
		assertEquals(State.STILL_NIGHT, progress.tick(true, null, true, false));
	}

	@Test
	void waitsForOthersUntilTheCallIsNearlyOver() {
		for (int i = 0; i < SleepProgress.OTHERS; i++) assertEquals(State.WAITING, progress.tick(true, null, true, true));
		assertEquals(State.STILL_NIGHT, progress.tick(true, null, true, true));
	}

	@Test
	void onceEnoughLieInBedTheNightHasItsTimeToPass() {
		for (int i = 0; i < SleepProgress.OTHERS; i++) progress.tick(true, null, true, true);
		for (int i = 0; i < SleepProgress.NIGHT; i++) assertEquals(State.WAITING, progress.tick(true, null, true, false));
		assertEquals(State.STILL_NIGHT, progress.tick(true, null, true, false));
	}

	@Test
	void whereTheNightAlwaysStaysThePlayerGetsUpAsSoonAsTheyLie() {
		assertEquals(State.WAITING, progress.tick(true, Refusal.NIGHT_STAYS, false, false));
		assertEquals(State.STILL_NIGHT, progress.tick(true, Refusal.NIGHT_STAYS, true, false));
	}

	@Test
	void aPlayerWhoCannotClickEndsIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.CLICKING, progress.tick(false, null, false, false));
		assertEquals(State.BLOCKED, progress.tick(false, null, false, false));
	}

	@Test
	void aServerThatDoesNotAnswerEndsIt() {
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, progress.tick(true, null, false, false));
		assertEquals(State.UNCONFIRMED, progress.tick(true, null, false, false));
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 1;
		for (int i = 0; i < WaitLimits.BLOCKED; i++, ticks++) progress.tick(false, null, false, false);
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++, ticks++) progress.tick(true, null, false, false);
		for (int i = 0; i < SleepProgress.OTHERS; i++, ticks++) progress.tick(true, null, true, true);
		for (int i = 0; i < SleepProgress.NIGHT; i++, ticks++) progress.tick(true, null, true, false);
		while (progress.tick(true, null, false, false) != State.AWAKE) ticks++;
		assertEquals(SleepProgress.MAX_TICKS, ticks);
	}
}
