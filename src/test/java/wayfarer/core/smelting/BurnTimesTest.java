package wayfarer.core.smelting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BurnTimesTest {
	@Test
	void aTimeIsFoundByItsName() {
		assertEquals(8 * Furnace.ITEM_TICKS, BurnTimes.ticks("minecraft:cooking/time_coal", FurnaceKind.FURNACE));
	}

	@Test
	void aFasterFurnaceBurnsAFuelInHalfTheTimeRoundedDown() {
		assertEquals(800, BurnTimes.ticks("minecraft:cooking/time_coal", FurnaceKind.BLAST_FURNACE));
		assertEquals(33, BurnTimes.ticks("minecraft:cooking/time_wool_carpets", FurnaceKind.SMOKER));
	}

	@Test
	void aTimeOfADataPackIsNotKnown() {
		assertEquals(0, BurnTimes.ticks("pack:cooking/time_coal", FurnaceKind.FURNACE));
	}
}
