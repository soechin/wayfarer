package wayfarer.core.smelting;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.Kv;
import wayfarer.core.smelting.Furnace.Stack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FurnaceTest {
	private static final Stack IRON = new Stack("raw_iron", 3, 0);
	private static final Stack PLANKS = new Stack("oak_planks", 2, 300);

	/** A plain furnace. */
	private static Furnace furnace(Stack input, Stack fuel, Stack result, int lit, int cooked) {
		return new Furnace(FurnaceKind.FURNACE, input, fuel, result, lit, cooked);
	}

	private static String told(Furnace furnace) {
		return furnace.tell(Kv.of("OK")).toString();
	}

	@Test
	void theTimeLeftIsWithoutWhatIsSmeltedAlready() {
		assertEquals(3 * Furnace.ITEM_TICKS - 50, furnace(IRON, PLANKS, null, 0, 50).ticks());
	}

	@Test
	void theTimeLeftIsOnlyForWhatThereIsFuelFor() {
		assertEquals(Furnace.ITEM_TICKS, furnace(IRON, null, null, 300, 0).ticks());
		assertEquals(0, furnace(IRON, null, null, 0, 50).ticks());
	}

	@Test
	void withTooLittleFuelItSaysForHowMany() {
		assertEquals("OK smelting=raw_iron left=3 fuel_for=1 hint=\"call smelt here with fuel for the rest\"", told(furnace(IRON, null, null, 300, 0)));
		assertEquals("OK smelting=raw_iron left=3 fuel_for=0 hint=\"call smelt here with fuel for the rest\"", told(furnace(IRON, null, null, 0, 50)));
	}

	@Test
	void whatIsSmeltedAlreadyNeedsNoFuelAnyMore() {
		assertEquals(1, furnace(IRON, null, null, 151, 50).fueled());
		assertEquals(0, furnace(IRON, null, null, 150, 50).fueled());
	}

	@Test
	void fuelThatIsGoneWithoutAFireIsAboutToBurn() {
		Stack plank = new Stack("oak_planks", 1, 300);
		assertTrue(furnace(IRON, plank, null, 0, 0).lighting(furnace(IRON, PLANKS, null, 0, 0)));
		assertTrue(furnace(IRON, null, null, 1, 50).lighting(furnace(IRON, plank, null, 4, 47)), "the last tick of the fuel before it");
		assertTrue(furnace(IRON, new Stack("bucket", 1, 0), null, 0, 0).lighting(furnace(IRON, new Stack("lava_bucket", 1, 20000), null, 0, 0)));
	}

	@Test
	void aFurnaceThatBurnsOrHasAllItsFuelIsNotAboutTo() {
		Stack plank = new Stack("oak_planks", 1, 300);
		assertFalse(furnace(IRON, plank, null, 300, 1).lighting(furnace(IRON, PLANKS, null, 0, 0)), "it burns");
		assertFalse(furnace(IRON, PLANKS, null, 90, 60).lighting(furnace(IRON, PLANKS, null, 100, 50)), "the fire goes on");
		assertFalse(furnace(IRON, null, null, 0, 0).lighting(furnace(IRON, null, null, 0, 0)), "there was none");
	}

	@Test
	void anEmptyFurnaceSmeltsNothing() {
		assertEquals("OK smelting=none", told(furnace(null, PLANKS, null, 100, 0)));
	}

	@Test
	void whatIsDoneAndStillInItIsTold() {
		Stack ingots = new Stack("iron_ingot", 2, 0);
		assertEquals("OK smelting=none done=2", told(furnace(null, null, ingots, 0, 0)));
		assertEquals("OK smelting=raw_iron done=2 left=3", told(furnace(IRON, PLANKS, ingots, 100, 0)));
	}

	@Test
	void aFasterFurnaceTakesHalfTheTime() {
		Furnace smoker = new Furnace(FurnaceKind.SMOKER, new Stack("beef", 3, 0), new Stack("oak_planks", 1, 150), null, 0, 50);
		assertEquals(250, smoker.work());
		assertEquals(2, smoker.fueled());
		assertEquals(150, smoker.ticks());
	}
}
