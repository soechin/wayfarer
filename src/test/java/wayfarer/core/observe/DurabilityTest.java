package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DurabilityTest {
	@Test
	void whatIsPreciousOrEnchantedIsToBeRepairedBeforeItBreaks() {
		assertTrue(Durability.toRepair(true, false, Durability.LAST_USES));
		assertTrue(Durability.toRepair(false, true, Durability.LAST_USES));
		assertFalse(Durability.toRepair(true, true, Durability.LAST_USES + 1));
	}

	@Test
	void anythingElseIsUsedUntilItBreaks() {
		assertFalse(Durability.toRepair(false, false, Durability.LAST_USES));
	}

	/** A wooden pickaxe has 59 uses, and one of diamond 1561. */
	@Test
	void aStepBeginsWithTheFirstUseThatIsNotMoreThanItsPercentage() {
		assertEquals(Durability.PLENTY, Durability.step(313, 1561));
		assertEquals(20, Durability.step(312, 1561));
		assertEquals(20, Durability.step(157, 1561));
		assertEquals(10, Durability.step(156, 1561));
		assertEquals(9, Durability.step(140, 1561));
		assertEquals(1, Durability.step(15, 1561));
		assertEquals(Durability.PLENTY, Durability.step(12, 59));
		assertEquals(20, Durability.step(11, 59));
		assertEquals(9, Durability.step(5, 59));
		assertEquals(2, Durability.step(1, 59));
	}
}
