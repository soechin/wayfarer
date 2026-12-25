package wayfarer.core.escaping;

import org.junit.jupiter.api.Test;
import wayfarer.core.escaping.EscapeProgress.Next;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EscapeProgressTest {
	private final EscapeProgress progress = new EscapeProgress();

	@Test
	void whoeverIsInLavaLeavesIt() {
		assertTrue(EscapeProgress.leaves(true, false, false));
		assertFalse(EscapeProgress.leaves(false, false, false));
	}

	@Test
	void whoeverRidesOrFliesDoesNot() {
		assertFalse(EscapeProgress.leaves(true, true, false));
		assertFalse(EscapeProgress.leaves(true, false, true));
	}

	@Test
	void ashoreFirstAndThenAwayFromTheEdge() {
		assertEquals(Next.ASHORE, progress.next(true, true));
		assertEquals(Next.AWAY, progress.next(false, false));
		assertEquals(Next.OUT, progress.next(false, false));
	}

	@Test
	void whoeverGetsBackIntoItBeginsAnew() {
		progress.next(true, true);
		progress.next(false, true);
		assertEquals(Next.ASHORE, progress.next(true, true));
		assertEquals(Next.AWAY, progress.next(false, true));
	}

	@Test
	void whoeverDoesNotGetOutGivesUp() {
		for (int i = 0; i < EscapeProgress.SWIMS; i++) assertEquals(Next.ASHORE, progress.next(true, true));
		assertEquals(Next.STUCK, progress.next(true, true));
	}

	@Test
	void whoeverBurnsPoursWaterAndTakesItBack() {
		progress.next(false, true);
		assertEquals(Next.POUR, progress.next(false, true));
		assertEquals(Next.TAKE_BACK, progress.next(false, false));
		assertEquals(Next.OUT, progress.next(false, false));
	}

	@Test
	void whoeverStillBurnsAfterThatWalksIntoWater() {
		progress.next(false, true);
		progress.next(false, true);
		assertEquals(Next.TAKE_BACK, progress.next(false, true));
		assertEquals(Next.BATHE, progress.next(false, true));
		assertEquals(Next.OUT, progress.next(false, true), "nothing else helps");
	}
}
