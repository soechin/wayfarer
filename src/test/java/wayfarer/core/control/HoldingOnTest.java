package wayfarer.core.control;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HoldingOnTest {
	@Test
	void whoeverHangsPressesSneak() {
		assertTrue(HoldingOn.pressesSneak(true, false, false, false, false, false));
	}

	@Test
	void whereNothingIsClimbedNobodyDoes() {
		assertFalse(HoldingOn.pressesSneak(false, false, false, false, false, false));
	}

	@Test
	void whoeverStandsDoesNot() {
		assertFalse(HoldingOn.pressesSneak(true, true, false, false, false, false));
	}

	@Test
	void inScaffoldingItWouldTakeThemDown() {
		assertFalse(HoldingOn.pressesSneak(true, false, true, false, false, false));
	}

	@Test
	void whoeverSwimsRidesOrFliesDoesNot() {
		assertFalse(HoldingOn.pressesSneak(true, false, false, true, false, false), "a ladder in water");
		assertFalse(HoldingOn.pressesSneak(true, false, false, false, true, false), "they would get off");
		assertFalse(HoldingOn.pressesSneak(true, false, false, false, false, true), "they would fly down");
	}
}
