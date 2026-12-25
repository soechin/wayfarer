package wayfarer.core.control;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AfloatTest {
	@Test
	void whoeverSwimsPressesJump() {
		assertTrue(Afloat.pressesJump(true, false, false, false, false), "at the surface");
		assertTrue(Afloat.pressesJump(true, false, true, false, false), "below it");
		assertTrue(Afloat.pressesJump(true, true, true, false, false), "on the bottom");
	}

	@Test
	void whoeverHasTheHeadOutOnTheirFeetDoesNot() {
		assertFalse(Afloat.pressesJump(true, true, false, false, false));
	}

	@Test
	void outOfWaterNobodyDoes() {
		assertFalse(Afloat.pressesJump(false, false, false, false, false));
	}

	@Test
	void whoeverRidesOrFliesDoesNot() {
		assertFalse(Afloat.pressesJump(true, false, true, true, false), "a boat or an animal");
		assertFalse(Afloat.pressesJump(true, false, true, false, true), "they would fly up");
	}
}
