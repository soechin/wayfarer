package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.using.EyeProgress.Eye;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EyeProgressTest {
	private final EyeProgress progress = new EyeProgress();

	@Test
	void anEyeIsFollowedUntilThePlayerHasItAgain() {
		assertFalse(progress.over(Eye.FLYING));
		assertFalse(progress.over(Eye.GONE));
		assertFalse(progress.over(Eye.FALLING));
		assertTrue(progress.over(Eye.SETTLED));
	}

	@Test
	void anEyeThatWasThrownCanTakeSecondsToAppear() {
		assertEquals(100, ticksUntilOver(Eye.UNSEEN));
	}

	@Test
	void theItemCanTakeSomeTicksToArrive() {
		progress.over(Eye.FLYING);
		assertEquals(10, ticksUntilOver(Eye.GONE));
	}

	@Test
	void anEyeThatNeverStopsFlyingIsNotFollowedForever() {
		assertEquals(180, ticksUntilOver(Eye.FLYING));
	}

	@Test
	void norIsOneThatFallsVeryDeep() {
		progress.over(Eye.GONE);
		assertEquals(60, ticksUntilOver(Eye.FALLING));
	}

	@Test
	void anEyeOnTheGroundIsWatchedALittleLonger() {
		progress.over(Eye.FALLING);
		assertEquals(10, ticksUntilOver(Eye.LYING));
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 0;
		for (Eye eye : new Eye[] {Eye.UNSEEN, Eye.FLYING, Eye.GONE, Eye.FALLING, Eye.LYING, Eye.GONE}) {
			EyeProgress alone = new EyeProgress();
			while (!alone.over(eye)) {
				assertFalse(progress.over(eye));
				ticks++;
			}
		}
		assertTrue(progress.over(Eye.SETTLED));
		assertEquals(EyeProgress.MAX_TICKS, ticks + 1);
	}

	/** How many ticks it is waited for. */
	private int ticksUntilOver(Eye eye) {
		int ticks = 0;
		while (!progress.over(eye)) ticks++;
		return ticks;
	}
}
