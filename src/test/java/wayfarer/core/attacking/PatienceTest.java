package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatienceTest {
	private final Patience patience = new Patience();

	@Test
	void isOverWhenAWholeRoundHasBroughtNothing() {
		wait(Patience.ROUND);
		assertEquals(Patience.ANY_TIME, patience.within());
		wait(1);
		assertTrue(patience.within() <= Patience.ROUND);
	}

	/** So the best moment of the next round can be chosen, and does come. */
	@Test
	void thenOneMoreRoundIsLeftAndGetsShorter() {
		wait(Patience.ROUND + 1);
		assertEquals(Patience.ROUND - 1, patience.within());
		wait(9);
		assertEquals(Patience.ROUND - 10, patience.within());
		wait(Patience.ROUND);
		assertEquals(0, patience.within());
	}

	@Test
	void aHitBeginsANewRound() {
		wait(Patience.ROUND + 1);
		patience.hit();
		assertEquals(Patience.ANY_TIME, patience.within());
		wait(Patience.ROUND);
		assertEquals(Patience.ANY_TIME, patience.within());
	}

	/** Each step makes up for three ticks. */
	@Test
	void stepsMakeUpForWhatWasWaited() {
		wait(Patience.ROUND + 1);
		for (int t = 0; t < 6; t++) patience.tick(true);
		assertTrue(patience.within() < Patience.ANY_TIME);
		patience.tick(true);
		assertEquals(Patience.ANY_TIME, patience.within());
	}

	@Test
	void whoGoesOnNowAndThenMayWaitInBetween() {
		for (int i = 0; i < 100; i++) {
			wait(3);
			patience.tick(true);
			assertEquals(Patience.ANY_TIME, patience.within());
		}
	}

	private void wait(int ticks) {
		for (int t = 0; t < ticks; t++) patience.tick(false);
	}
}
