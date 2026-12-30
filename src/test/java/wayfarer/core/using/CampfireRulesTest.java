package wayfarer.core.using;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CampfireRulesTest {
	private static final String CAMPFIRE = "campfire at 1,2,3";

	@Test
	void foodCooksOnACampfireThatBurns() {
		assertNull(CampfireRules.refusal("beef", CAMPFIRE, true, true, null));
	}

	@Test
	void foodCooksOnNothingElse() {
		assertEquals("ERR NOT_ALLOWED | beef does nothing to stone at 1,2,3 | hint=name the position of a campfire that burns, to cook it",
			CampfireRules.refusal("beef", "stone at 1,2,3", false, false, null).text());
	}

	@Test
	void nothingCooksWithoutAFire() {
		assertEquals("ERR NOT_ALLOWED | campfire at 1,2,3 does not burn, so nothing cooks on it | hint=light it with flint_and_steel first",
			CampfireRules.refusal("beef", CAMPFIRE, true, false, null).text());
	}

	@Test
	void aFullOneTakesNoMore() {
		assertEquals("ERR NOT_ALLOWED | 4 pieces lie on campfire at 1,2,3 already, and no more fit"
			+ " | hint=use another campfire, or call it again when one of them is done, which takes at most 30 seconds",
			CampfireRules.refusal("beef", CAMPFIRE, true, true, 4).text());
	}
}
