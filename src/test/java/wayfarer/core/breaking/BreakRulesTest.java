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
	void blocksWithoutWhichThePlayerWouldFallWithOthersStay() {
		assertEquals("gravel at 1,2,3 would give way under you",
			BreakRules.refusal(new BreakRules.Block("gravel at 1,2,3", null, false, null, null)));
	}

	@Test
	void blocksWithoutWhichThePlayerWouldFallBadlyStay() {
		assertEquals("you would fall onto lava at 1,2,3", refusal("onto lava at 1,2,3", null, null));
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

	@Test
	void theHintIsAnotherPlaceToStandWhereThatHelps() {
		String down = "to get down, call goto to the place where your feet are to be, or make_path when goto finds no way; to take this block, call goto to a place beside it, then call it again";
		assertEquals(down, BreakRules.hint(new BreakRules.Block("gravel at 1,2,3", null, false, null, null)));
		assertEquals(down, BreakRules.hint(new BreakRules.Block(null, "4 blocks or more", false, "lava in or beside it", "gravel at 1,2,3")));
		assertEquals("call goto to a place that is not below what would fall, then call it again",
			BreakRules.hint(new BreakRules.Block(null, null, false, null, "gravel at 1,2,3")));
		assertNull(BreakRules.hint(new BreakRules.Block(null, null, false, "lava in or beside it", "gravel at 1,2,3")), "lava flows wherever the player stands");
	}

	private static String refusal(String fall, String fluid, String fallsOnBody) {
		return BreakRules.refusal(new BreakRules.Block(null, fall, false, fluid, fallsOnBody));
	}
}
