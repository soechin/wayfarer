package wayfarer.core.using;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FireRulesTest {
	private static final String PLANKS = "oak_planks at 1,2,3";

	@Test
	void fireMayBeLitWhereNothingBurns() {
		assertNull(FireRules.refusal("fire", null));
	}

	@Test
	void fireIsNotLitWhereItWouldSpread() {
		assertEquals("ERR NOT_ALLOWED | the fire would spread to oak_planks at 1,2,3"
			+ " | hint=light it at least 3 blocks beside or above what burns, or 6 below it", FireRules.refusal("fire", PLANKS).text());
	}

	@Test
	void soulFireDoesNotSpread() {
		assertNull(FireRules.refusal("soul_fire", PLANKS));
	}

	@Test
	void aPortalMayBeLitBesideWhatBurns() {
		assertNull(FireRules.refusal("nether_portal", PLANKS));
	}
}
