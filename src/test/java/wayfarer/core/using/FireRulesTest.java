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

	@Test
	void whatBurnsByItselfMayBeLit() {
		assertNull(FireRules.itself("candle at 1,2,3", false, false, null));
	}

	@Test
	void whatBurnsAlreadyIsNotLit() {
		assertEquals("ERR NOT_ALLOWED | candle at 1,2,3 burns already | hint=leave it as it is, or pick another one",
			FireRules.itself("candle at 1,2,3", true, false, null).text());
	}

	@Test
	void nothingIsLitInWater() {
		assertEquals("ERR NOT_ALLOWED | campfire at 1,2,3 is full of water, in which it cannot burn | hint=place one where there is no water",
			FireRules.itself("campfire at 1,2,3", false, true, null).text());
	}

	@Test
	void nothingIsLitThatWouldHurtThePlayer() {
		assertEquals("ERR NOT_ALLOWED | you are in that place, and campfire would hurt you | hint=call goto to a place beside it, then call it again",
			FireRules.itself("campfire at 1,2,3", false, false, "you are in that place, and campfire would hurt you").text());
	}
}
