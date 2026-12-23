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
		// 3 * 200 - 50 = 550 ticks are 27.5 seconds.
		assertEquals("OK smelting=raw_iron left=3 seconds=28", told(new Furnace(IRON, PLANKS, null, 0, 50)));
	}

	@Test
	void withTooLittleFuelItSaysForHowMany() {
		assertEquals("OK smelting=raw_iron left=3 fuel_for=1 seconds=10", told(new Furnace(IRON, null, null, 300, 0)));
		assertEquals("OK smelting=raw_iron left=3 fuel_for=0 seconds=0", told(new Furnace(IRON, null, null, 0, 50)));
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
		assertEquals("OK smelting=raw_iron done=2 left=3 seconds=30", told(new Furnace(IRON, PLANKS, ingots, 100, 0)));
	}
}
