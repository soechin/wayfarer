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
		assertEquals(Next.ASHORE, progress.inLava(1));
		assertEquals(Next.AWAY, progress.ashore(false, false));
		assertEquals(Next.OUT, progress.ashore(false, false));
	}

	@Test
	void whoeverGetsBackIntoItBeginsAnew() {
		progress.inLava(1);
		progress.ashore(true, false);
		assertEquals(Next.ASHORE, progress.inLava(1));
		assertEquals(Next.AWAY, progress.ashore(true, false));
	}

	@Test
	void whoeverDoesNotGetOutGivesUp() {
		for (int i = 0; i < EscapeProgress.SWIMS; i++) assertEquals(Next.ASHORE, progress.inLava(1));
		assertEquals(Next.STUCK, progress.inLava(1));
	}

	@Test
	void withoutAShoreTheyDrinkAndDig() {
		assertEquals(Next.DRINK, progress.inLava(EscapeProgress.NO_SHORE));
		assertEquals(Next.DIG, progress.inLava(EscapeProgress.NO_SHORE));
		assertEquals(Next.ASHORE, progress.inLava(1));
	}

	@Test
	void whoeverDigsInVainGivesUp() {
		for (int i = 0; i < EscapeProgress.DIGS; i++) {
			assertEquals(Next.DRINK, progress.inLava(EscapeProgress.NO_SHORE), "again, because the potion can be over");
			assertEquals(Next.DIG, progress.inLava(EscapeProgress.NO_SHORE));
		}
		progress.inLava(EscapeProgress.NO_SHORE);
		assertEquals(Next.STUCK, progress.inLava(EscapeProgress.NO_SHORE));
	}

	@Test
	void whereTheShoreIsTooFarTheyDrinkFirst() {
		assertEquals(Next.DRINK, progress.inLava(EscapeProgress.FAR));
		assertEquals(Next.ASHORE, progress.inLava(EscapeProgress.FAR), "only once");
		assertEquals(Next.ASHORE, new EscapeProgress().inLava(EscapeProgress.FAR - 1));
	}

	@Test
	void whoeverBurnsPoursWaterAndTakesItBack() {
		progress.ashore(true, false);
		assertEquals(Next.POUR, progress.ashore(true, false));
		assertEquals(Next.TAKE_BACK, progress.ashore(false, false));
		assertEquals(Next.OUT, progress.ashore(false, false));
	}

	@Test
	void whoeverStillBurnsAfterThatWalksIntoWater() {
		progress.ashore(true, false);
		progress.ashore(true, false);
		assertEquals(Next.TAKE_BACK, progress.ashore(true, false));
		assertEquals(Next.BATHE, progress.ashore(true, false));
		assertEquals(Next.OUT, progress.ashore(true, false), "nothing else helps");
	}

	@Test
	void withoutWaterTheyEatAndThenLookForItAgain() {
		progress.ashore(true, true);
		progress.ashore(true, true);
		progress.ashore(true, true);
		assertEquals(Next.BATHE, progress.ashore(true, true));
		assertEquals(Next.EAT, progress.ashore(true, true));
		assertEquals(Next.BATHE, progress.ashore(true, true), "with more health it can be near enough");
		assertEquals(Next.EAT, progress.ashore(true, true));
		assertEquals(Next.OUT, progress.ashore(false, true), "without fire they do not eat");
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
		for (int i = 0; i < 4; i++) progress.ashore(true, true);
		assertEquals(Next.OUT, progress.ashore(true, true));
	}

	@Test
	void waterIsNearEnoughIfTheyGetThereAlive() {
		assertTrue(EscapeProgress.reaches(5, 3));
		assertFalse(EscapeProgress.reaches(5, 2));
		assertTrue(EscapeProgress.reaches(20, 6));
		assertFalse(EscapeProgress.reaches(20, 5));
	}
}
