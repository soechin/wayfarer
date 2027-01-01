package wayfarer.core.mining;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AmountTest {
	@Test
	void oneStackIsTheMost() {
		assertNull(Amount.refusal(1));
		assertNull(Amount.refusal(64));
		assertEquals("ERR INVALID_ARGUMENT | count must be from 1 to 64", Amount.refusal(65).text().replaceFirst(" \\| hint=.*", ""));
		assertEquals("count must be from 1 to 64", Amount.refusal(0).reason());
	}

	@Test
	void itGoesOnUntilThereAreEnough() {
		assertTrue(Amount.goesOn(4, 5, false, false));
		assertTrue(Amount.goesOn(4, 5, true, false));
	}

	@Test
	void withTheRightToolWhatWasBegunIsFinished() {
		assertTrue(Amount.goesOn(5, 5, true, true));
		assertFalse(Amount.goesOn(5, 5, true, false));
	}

	@Test
	void withoutItNotOneBlockMoreIsTaken() {
		assertFalse(Amount.goesOn(5, 5, false, true));
	}

	@Test
	void whatTheMissingToolCostsIsToldOnlyWhenOneIsMissing() {
		assertEquals("without wooden_axe or better, each block takes longer, and mine stops as soon as it has count blocks", Amount.slow("wooden_axe"));
		assertNull(Amount.slow(null));
	}
}
