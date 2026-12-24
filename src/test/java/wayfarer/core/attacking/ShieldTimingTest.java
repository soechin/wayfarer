package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShieldTimingTest {
	/** More than any that matters. */
	private static final int NO_BLAST = 30;

	private final ShieldTiming timing = new ShieldTiming();

	@Test
	void whenNothingIsNearItIsLowered() {
		assertTrue(timing.mayLower(List.of(), NO_BLAST));
	}

	@Test
	void afterABlowItIsLoweredUntilTheNextOneIsClose() {
		assertTrue(timing.mayLower(List.of(0), NO_BLAST));
		assertTrue(timing.mayLower(List.of(20 - ShieldTiming.OPEN), NO_BLAST));
		assertFalse(timing.mayLower(List.of(20 - ShieldTiming.OPEN + 1), NO_BLAST));
	}

	@Test
	void theFirstBlowIsWaitedFor() {
		assertFalse(timing.mayLower(List.of(ShieldTiming.NEVER), NO_BLAST));
	}

	@Test
	void oneThatIsAboutToHitIsEnough() {
		assertFalse(timing.mayLower(List.of(1, 19), NO_BLAST));
	}

	@Test
	void anExplosionIsWaitedFor() {
		assertTrue(timing.mayLower(List.of(), ShieldTiming.OPEN + 1));
		assertFalse(timing.mayLower(List.of(), ShieldTiming.OPEN));
	}

	@Test
	void whenNoBlowComesItIsLoweredAllTheSame() {
		for (int i = 0; i < 2; i++) {
			for (int tick = 0; tick < ShieldTiming.PATIENCE; tick++) assertFalse(timing.mayLower(List.of(ShieldTiming.NEVER), NO_BLAST));
			assertTrue(timing.mayLower(List.of(ShieldTiming.NEVER), NO_BLAST));
		}
	}
}
