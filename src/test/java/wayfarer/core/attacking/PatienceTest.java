package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatienceTest {
	private final Patience patience = new Patience();

	@Test
	void isOverWhenAWholeRoundHasBroughtNothing() {
		wait(Patience.ROUND);
		assertEquals(Patience.ANY_TIME, patience.within(false));
		wait(1);
		assertTrue(patience.within(false) <= Patience.ROUND);
	}

	/** So the best moment of the next round can be chosen, and does come. */
	@Test
	void thenOneMoreRoundIsLeftAndGetsShorter() {
		wait(Patience.ROUND + 1);
		assertEquals(Patience.ROUND - 1, patience.within(false));
		wait(9);
		assertEquals(Patience.ROUND - 10, patience.within(false));
		wait(Patience.ROUND);
		assertEquals(0, patience.within(false));
	}

	@Test
	void aHitBeginsANewRound() {
		wait(Patience.ROUND + 1);
		patience.hit();
		assertEquals(Patience.ANY_TIME, patience.within(false));
		wait(Patience.ROUND);
		assertEquals(Patience.ANY_TIME, patience.within(false));
	}

	/** Each step makes up for three ticks. */
	@Test
	void stepsMakeUpForWhatWasWaited() {
		wait(Patience.ROUND + 1);
		for (int t = 0; t < 6; t++) patience.tick(true, false);
		assertTrue(patience.within(false) < Patience.ANY_TIME);
		patience.tick(true, false);
		assertEquals(Patience.ANY_TIME, patience.within(false));
	}

	@Test
	void whoGoesOnNowAndThenMayWaitInBetween() {
		for (int i = 0; i < 100; i++) {
			wait(3);
			patience.tick(true, false);
			assertEquals(Patience.ANY_TIME, patience.within(false));
		}
	}

	/** Whoever lowers the shield before a creeper that swells, because they have waited long enough, is hurt for nothing. */
	@Test
	void nobodyHurriesWhileItPassesByItself() {
		wait(Patience.ROUND + 1);
		assertEquals(Patience.ANY_TIME, patience.within(true));
		for (int t = 0; t < 30; t++) patience.tick(false, true);
		assertEquals(Patience.ROUND - 1, patience.within(false), "as before");
	}

	private void wait(int ticks) {
		for (int t = 0; t < ticks; t++) patience.tick(false, false);
	}
}
