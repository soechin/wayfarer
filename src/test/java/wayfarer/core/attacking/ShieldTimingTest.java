package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShieldTimingTest {
	private final ShieldTiming timing = new ShieldTiming();

	@Test
	void thePlayerHitsWhenNothingCanHurtThemMeanwhile() {
		assertTrue(timing.mayHit(false));
		assertFalse(timing.mayHit(true));
	}

	@Test
	void whenNoBlowComesTheyHitAllTheSame() {
		for (int i = 0; i < 2; i++) {
			for (int tick = 0; tick < ShieldTiming.PATIENCE; tick++) assertFalse(timing.mayHit(true));
			assertTrue(timing.mayHit(true));
		}
	}

	@Test
	void afterAHitTheyWaitAsLongAgain() {
		for (int tick = 0; tick < ShieldTiming.PATIENCE; tick++) timing.mayHit(true);
		assertTrue(timing.mayHit(false));
		assertFalse(timing.mayHit(true));
	}
}
