package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.HuntProgress.State;
import wayfarer.core.control.WaitLimits;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HuntProgressTest {
	private static final double NEAR = 5;

	private final HuntProgress progress = new HuntProgress();

	@Test
	void aWayIsLookedForAtOnce() {
		assertEquals(State.LOOK_AGAIN, progress.tick(false, 0, NEAR));
		assertEquals(State.GO_ON, progress.tick(true, 0, NEAR));
	}

	@Test
	void whenTheAnimalHasMovedANewWayIsLookedForButNotTooOften() {
		progress.tick(false, 0, NEAR);
		for (int i = 0; i < WaitLimits.SECOND; i++) assertEquals(State.GO_ON, progress.tick(true, 3, NEAR));
		assertEquals(State.LOOK_AGAIN, progress.tick(true, 3, NEAR));
	}

	@Test
	void whenItHasHardlyMovedTheWayIsStillGood() {
		progress.tick(false, 0, NEAR);
		for (int i = 0; i < 2 * WaitLimits.SECOND; i++) assertEquals(State.GO_ON, progress.tick(true, 2, NEAR));
	}

	@Test
	void afterTheWalkANewWayIsLookedFor() {
		progress.tick(false, 0, NEAR);
		for (int i = 0; i < WaitLimits.SECOND; i++) assertEquals(State.GO_ON, progress.tick(false, 0, NEAR));
		assertEquals(State.LOOK_AGAIN, progress.tick(false, 0, NEAR));
	}

	@Test
	void anAnimalThatIsTooFarAwayIsLeftAlone() {
		assertEquals(State.LOOK_AGAIN, progress.tick(false, 0, HuntProgress.FARTHEST));
		assertEquals(State.GOT_AWAY, progress.tick(true, 0, HuntProgress.FARTHEST + 0.1));
	}

	@Test
	void itEndsWithinTheMostTicks() {
		for (int i = 0; i < HuntProgress.MAX_TICKS; i++) progress.tick(true, 0, NEAR);
		assertEquals(State.GOT_AWAY, progress.tick(true, 0, NEAR));
	}

	@Test
	void withoutAWaySeveralTimesInARowItIsLeftForAnother() {
		assertFalse(progress.isCutOff(false));
		assertFalse(progress.isCutOff(false));
		assertFalse(progress.isCutOff(true));
		assertFalse(progress.isCutOff(false));
		assertFalse(progress.isCutOff(false));
		assertTrue(progress.isCutOff(false));
		// The next animal gets as many tries.
		assertFalse(progress.isCutOff(false));
	}
}
