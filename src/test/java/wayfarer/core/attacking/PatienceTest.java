package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatienceTest {
	private final Patience patience = new Patience();

	@Test
	void isOverWhenAWholeRoundHasBroughtNothing() {
		wait(Patience.ROUND);
		assertFalse(patience.isOver());
		wait(1);
		assertTrue(patience.isOver());
	}

	@Test
	void aHitBeginsANewRound() {
		wait(Patience.ROUND + 1);
		patience.hit();
		assertFalse(patience.isOver());
		wait(Patience.ROUND);
		assertFalse(patience.isOver());
	}

	/** Each step makes up for three ticks. */
	@Test
	void stepsMakeUpForWhatWasWaited() {
		wait(Patience.ROUND + 1);
		for (int t = 0; t < 6; t++) patience.tick(true);
		assertTrue(patience.isOver());
		patience.tick(true);
		assertFalse(patience.isOver());
	}

	@Test
	void whoGoesOnNowAndThenMayWaitInBetween() {
		for (int i = 0; i < 100; i++) {
			wait(3);
			patience.tick(true);
			assertFalse(patience.isOver());
		}
	}

	private void wait(int ticks) {
		for (int t = 0; t < ticks; t++) patience.tick(false);
	}
}
