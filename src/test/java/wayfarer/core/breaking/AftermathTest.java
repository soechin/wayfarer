package wayfarer.core.breaking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AftermathTest {
	private final Aftermath aftermath = new Aftermath();

	@Test
	void itIsOverWhenNothingHasComeForAWhile() {
		assertFalse(aftermath.begun());
		for (int i = 0; i < Drops.NOTHING_TICKS; i++) assertFalse(aftermath.over(false, false));
		assertTrue(aftermath.begun());
		assertTrue(aftermath.over(false, false));
	}

	@Test
	void waitsWhileThereIsMoreToCome() {
		for (int i = 0; i <= Drops.NOTHING_TICKS; i++) assertFalse(aftermath.over(true, false));
		for (int i = 0; i < Drops.NOTHING_TICKS; i++) assertFalse(aftermath.over(false, false), "and then for what comes late");
		assertTrue(aftermath.over(false, false));
	}

	@Test
	void waitsUntilThePlayerHasLanded() {
		for (int i = 0; i <= Drops.NOTHING_TICKS; i++) assertFalse(aftermath.over(false, true));
		assertTrue(aftermath.over(false, false));
	}

	@Test
	void doesNotWaitLongerForWhatNeverEnds() {
		for (int i = 0; i < Drops.MAX_TICKS; i++) assertFalse(aftermath.over(true, true));
		assertTrue(aftermath.over(true, true));
	}
}
