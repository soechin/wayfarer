package wayfarer.core.items;

import org.junit.jupiter.api.Test;
import wayfarer.core.items.ArrivalProgress.Seen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArrivalProgressTest {
	private final ArrivalProgress progress = new ArrivalProgress();

	@Test
	void aCatchIsFollowedUntilThePlayerHasIt() {
		assertFalse(progress.over(Seen.MOVING));
		assertFalse(progress.over(Seen.GONE));
		assertTrue(progress.over(Seen.CARRIED));
	}

	@Test
	void aLineWithoutACatchIsOverSoon() {
		assertEquals(10, ticksUntilOver(Seen.NOTHING));
	}

	@Test
	void aCatchCanBeInTheInventoryBeforeItIsSeen() {
		assertFalse(progress.over(Seen.NOTHING));
		assertTrue(progress.over(Seen.CARRIED));
	}

	@Test
	void aCatchThatFloatsIsNotFollowedForever() {
		assertEquals(60, ticksUntilOver(Seen.MOVING));
	}

	@Test
	void oneThatLiesOnTheGroundIsWatchedALittleLonger() {
		progress.over(Seen.MOVING);
		assertEquals(5, ticksUntilOver(Seen.LYING));
	}

	@Test
	void oneThatBouncesIsNotFollowedForever() {
		int ticks = 0;
		while (!progress.over(ticks % 6 == 0 ? Seen.LYING : Seen.MOVING)) ticks++;
		assertEquals(30, ticks);
	}

	@Test
	void theInventoryCanTakeSomeTicksToFollow() {
		progress.over(Seen.MOVING);
		assertEquals(10, ticksUntilOver(Seen.GONE));
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 0;
		for (Seen seen : Seen.values()) {
			ArrivalProgress alone = new ArrivalProgress();
			while (!alone.over(seen)) {
				assertFalse(progress.over(seen));
				ticks++;
			}
		}
		assertEquals(ArrivalProgress.MAX_TICKS, ticks + 1);
	}

	/** How many ticks it is waited for. */
	private int ticksUntilOver(Seen seen) {
		int ticks = 0;
		while (!progress.over(seen)) ticks++;
		return ticks;
	}
}
