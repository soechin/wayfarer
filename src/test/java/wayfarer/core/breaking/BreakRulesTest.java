package wayfarer.core.breaking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BreakRulesTest {
	@Test
	void blocksWithNothingAroundMayBeBroken() {
		assertNull(refusal(false, null, null));
	}

	@Test
	void blocksBelowThePlayerStay() {
		assertEquals("it is below you, so you could fall", refusal(true, null, null));
	}

	@Test
	void blocksThatHoldBackAFluidStay() {
		assertEquals("there is lava in or beside it, which would flow out", refusal(false, "lava in or beside it", null));
	}

	@Test
	void blocksThatKeepSomethingFromFallingOnThePlayerStay() {
		assertEquals("gravel at 1,2,3 would fall on you", refusal(false, null, "gravel at 1,2,3"));
	}

	@Test
	void whoIsBuriedMayDigAlthoughMoreFalls() {
		assertNull(BreakRules.refusal(new BreakRules.Block(false, true, null, "gravel at 1,2,3")));
	}

	@Test
	void theFirstRuleThatAppliesIsTheReason() {
		String fluid = "lava in or beside it";
		String falls = "gravel at 1,2,3";
		assertEquals(refusal(true, null, null), refusal(true, fluid, falls));
		assertEquals(refusal(false, fluid, null), refusal(false, fluid, falls));
	}

	private static String refusal(boolean underBody, String fluid, String fallsOnBody) {
		return BreakRules.refusal(new BreakRules.Block(underBody, false, fluid, fallsOnBody));
	}
}
