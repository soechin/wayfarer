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
		assertEquals(Next.ASHORE, progress.next(true, true, false));
		assertEquals(Next.AWAY, progress.next(false, false, false));
		assertEquals(Next.OUT, progress.next(false, false, false));
	}

	@Test
	void whoeverGetsBackIntoItBeginsAnew() {
		progress.next(true, true, false);
		progress.next(false, true, false);
		assertEquals(Next.ASHORE, progress.next(true, true, false));
		assertEquals(Next.AWAY, progress.next(false, true, false));
	}

	@Test
	void whoeverDoesNotGetOutGivesUp() {
		for (int i = 0; i < EscapeProgress.SWIMS; i++) assertEquals(Next.ASHORE, progress.next(true, true, false));
		assertEquals(Next.STUCK, progress.next(true, true, false));
	}

	@Test
	void whoeverBurnsPoursWaterAndTakesItBack() {
		progress.next(false, true, false);
		assertEquals(Next.POUR, progress.next(false, true, false));
		assertEquals(Next.TAKE_BACK, progress.next(false, false, false));
		assertEquals(Next.OUT, progress.next(false, false, false));
	}

	@Test
	void whoeverStillBurnsAfterThatWalksIntoWater() {
		progress.next(false, true, false);
		progress.next(false, true, false);
		assertEquals(Next.TAKE_BACK, progress.next(false, true, false));
		assertEquals(Next.BATHE, progress.next(false, true, false));
		assertEquals(Next.OUT, progress.next(false, true, false), "nothing else helps");
	}

	@Test
	void withoutWaterTheyEatAndThenLookForItAgain() {
		progress.next(false, true, true);
		progress.next(false, true, true);
		progress.next(false, true, true);
		assertEquals(Next.BATHE, progress.next(false, true, true));
		assertEquals(Next.EAT, progress.next(false, true, true));
		assertEquals(Next.BATHE, progress.next(false, true, true), "with more health it can be near enough");
		assertEquals(Next.EAT, progress.next(false, true, true));
		assertEquals(Next.OUT, progress.next(false, false, true), "without fire they do not eat");
	}

	@Test
	void theFireTakesOneHealthASecondForFifteenSeconds() {
		progress.tick(true);
		assertEquals(15, progress.loses());
		for (int i = 0; i < 100; i++) progress.tick(false);
		assertEquals(10, progress.loses());
		progress.tick(true);
		assertEquals(15, progress.loses());
	}

	@Test
	void whatBurnsLongerIsNoReasonToEat() {
		for (int i = 0; i < 400; i++) progress.tick(false);
		assertEquals(0, progress.loses());
		for (int i = 0; i < 4; i++) progress.next(false, true, true);
		assertEquals(Next.OUT, progress.next(false, true, true));
	}

	@Test
	void waterIsNearEnoughIfTheyGetThereAlive() {
		assertTrue(EscapeProgress.reaches(5, 3));
		assertFalse(EscapeProgress.reaches(5, 2));
		assertTrue(EscapeProgress.reaches(20, 6));
		assertFalse(EscapeProgress.reaches(20, 5));
	}
}
