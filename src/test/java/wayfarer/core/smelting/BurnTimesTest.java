package wayfarer.core.smelting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BurnTimesTest {
	@Test
	void aTimeIsFoundByItsName() {
		assertEquals(8 * Furnace.ITEM_TICKS, BurnTimes.ticks("minecraft:cooking/time_coal"));
	}

	@Test
	void aTimeOfADataPackIsNotKnown() {
		assertEquals(0, BurnTimes.ticks("pack:cooking/time_coal"));
	}
}
