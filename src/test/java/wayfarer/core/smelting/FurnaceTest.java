package wayfarer.core.smelting;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.Kv;
import wayfarer.core.smelting.Furnace.Stack;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FurnaceTest {
	private static final Stack IRON = new Stack("raw_iron", 3, 0);
	private static final Stack PLANKS = new Stack("oak_planks", 2, 300);

	private static String told(Furnace furnace) {
		return furnace.tell(Kv.of("OK")).toString();
	}

	@Test
	void theTimeLeftIsWithoutWhatIsSmeltedAlready() {
		assertEquals(3 * Furnace.ITEM_TICKS - 50, new Furnace(IRON, PLANKS, null, 0, 50).ticks());
	}

	@Test
	void theTimeLeftIsOnlyForWhatThereIsFuelFor() {
		assertEquals(Furnace.ITEM_TICKS, new Furnace(IRON, null, null, 300, 0).ticks());
		assertEquals(0, new Furnace(IRON, null, null, 0, 50).ticks());
	}

	@Test
	void withTooLittleFuelItSaysForHowMany() {
		assertEquals("OK smelting=raw_iron left=3 fuel_for=1", told(new Furnace(IRON, null, null, 300, 0)));
		assertEquals("OK smelting=raw_iron left=3 fuel_for=0", told(new Furnace(IRON, null, null, 0, 50)));
	}

	@Test
	void whatIsSmeltedAlreadyNeedsNoFuelAnyMore() {
		assertEquals(1, new Furnace(IRON, null, null, 151, 50).fueled());
		assertEquals(0, new Furnace(IRON, null, null, 150, 50).fueled());
	}

	@Test
	void anEmptyFurnaceSmeltsNothing() {
		assertEquals("OK smelting=none", told(new Furnace(null, PLANKS, null, 100, 0)));
	}

	@Test
	void whatIsDoneAndStillInItIsTold() {
		Stack ingots = new Stack("iron_ingot", 2, 0);
		assertEquals("OK smelting=none done=2", told(new Furnace(null, null, ingots, 0, 0)));
		assertEquals("OK smelting=raw_iron done=2 left=3", told(new Furnace(IRON, PLANKS, ingots, 100, 0)));
	}
}
