package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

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
}
