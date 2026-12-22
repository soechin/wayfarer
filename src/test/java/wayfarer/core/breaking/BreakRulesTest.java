package wayfarer.core.breaking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BreakRulesTest {
	@Test
	void naturalBlocksWithNothingAroundMayBeBroken() {
		assertNull(refusal("oak_log", false, null, null, null));
	}

	@Test
	void blocksAPlayerMayHavePlacedStay() {
		assertEquals("oak_planks is not on the list of natural blocks you may break; a player may have put it there",
			refusal("oak_planks", false, null, null, null));
	}

	@Test
	void blocksOfOtherModsStayWhateverTheirName() {
		assertEquals("othermod:stone is not on the list of natural blocks you may break; a player may have put it there",
			refusal("othermod:stone", false, null, null, null));
	}

	@Test
	void blocksBelowThePlayerStay() {
		assertEquals("it is below you, so you could fall", refusal("stone", true, null, null, null));
	}

	@Test
	void blocksThatHoldBackAFluidStay() {
		assertEquals("there is lava in or beside it, which would flow out", refusal("stone", false, "lava in or beside it", null, null));
	}

	@Test
	void blocksThatHoldUpSomethingOfAPlayerStay() {
		assertEquals("it holds up torch at 1,2,3, which is not a natural block", refusal("stone", false, null, "torch at 1,2,3", null));
	}

	@Test
	void blocksThatKeepSomethingFromFallingOnThePlayerStay() {
		assertEquals("gravel at 1,2,3 would fall on you", refusal("stone", false, null, null, "gravel at 1,2,3"));
	}

	@Test
	void whoIsBuriedMayDigAlthoughMoreFalls() {
		assertNull(BreakRules.refusal(new BreakRules.Block("gravel", false, true, null, null, "gravel at 1,2,3")));
	}

	@Test
	void theFirstRuleThatAppliesIsTheReason() {
		String fluid = "lava in or beside it";
		String holds = "torch at 1,2,3";
		String falls = "gravel at 1,2,3";
		assertEquals(refusal("oak_planks", false, null, null, null), refusal("oak_planks", true, fluid, holds, falls));
		assertEquals(refusal("stone", true, null, null, null), refusal("stone", true, fluid, holds, falls));
		assertEquals(refusal("stone", false, fluid, null, null), refusal("stone", false, fluid, holds, falls));
		assertEquals(refusal("stone", false, null, holds, null), refusal("stone", false, null, holds, falls));
	}

	private static String refusal(String id, boolean underBody, String fluid, String holds, String fallsOnBody) {
		return BreakRules.refusal(new BreakRules.Block(id, underBody, false, fluid, holds, fallsOnBody));
	}
}
