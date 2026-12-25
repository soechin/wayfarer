package wayfarer.core.road;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DarknessTest {
	private static final int TORCH = 14;
	private static final int OVERWORLD = 0;
	private static final int NETHER = 15;

	@Test
	void aPlaceWithoutAnyLightNeedsATorch() {
		assertTrue(Darkness.needsTorch(0, 0, OVERWORLD, TORCH));
	}

	@Test
	void theFaintestLightOfABlockIsEnough() {
		assertFalse(Darkness.needsTorch(1, 0, OVERWORLD, TORCH));
	}

	@Test
	void whereDaylightGetsToThereIsNone() {
		assertFalse(Darkness.needsTorch(0, 1, OVERWORLD, TORCH));
	}

	@Test
	void inTheNetherThereIsNone() {
		assertFalse(Darkness.needsTorch(0, 0, NETHER, TORCH));
	}
}
