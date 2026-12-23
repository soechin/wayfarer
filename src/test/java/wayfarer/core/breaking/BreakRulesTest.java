package wayfarer.core.breaking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BreakRulesTest {
	@Test
	void blocksWithNothingAroundMayBeBroken() {
		assertNull(refusal(null, null, null));
	}

	@Test
	void blocksWithoutWhichThePlayerWouldFallBadlyStay() {
		assertEquals("you would fall onto lava at 1,2,3", refusal("onto lava at 1,2,3", null, null));
	}

	@Test
	void blocksWithoutWhichThePlayerWouldFallWithOthersStay() {
		assertEquals("gravel at 1,2,3 would give way under you",
			BreakRules.refusal(new BreakRules.Block("gravel at 1,2,3", null, false, null, null)));
	}

	@Test
	void blocksThatHoldBackAFluidStay() {
		assertEquals("there is lava in or beside it, which would flow out", refusal(null, "lava in or beside it", null));
	}

	@Test
	void blocksThatKeepSomethingFromFallingOnThePlayerStay() {
		assertEquals("gravel at 1,2,3 would fall on you", refusal(null, null, "gravel at 1,2,3"));
	}

	@Test
	void whoIsBuriedMayDigAlthoughMoreFalls() {
		assertNull(BreakRules.refusal(new BreakRules.Block(null, null, true, null, "gravel at 1,2,3")));
	}

	@Test
	void theFirstRuleThatAppliesIsTheReason() {
		String givesWay = "sand at 1,2,3";
		String fall = "4 blocks or more";
		String fluid = "lava in or beside it";
		String falls = "gravel at 1,2,3";
		assertEquals("sand at 1,2,3 would give way under you", BreakRules.refusal(new BreakRules.Block(givesWay, fall, false, fluid, falls)));
		assertEquals(refusal(fall, null, null), refusal(fall, fluid, falls));
		assertEquals(refusal(null, fluid, null), refusal(null, fluid, falls));
	}

	private static String refusal(String fall, String fluid, String fallsOnBody) {
		return BreakRules.refusal(new BreakRules.Block(null, fall, false, fluid, fallsOnBody));
	}
}
