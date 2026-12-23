package wayfarer.core.placing;

import org.junit.jupiter.api.Test;
import wayfarer.core.placing.PlaceRules.Place;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlaceRulesTest {
	private static final String GRAVEL = "gravel at 1,2,3";

	@Test
	void aBlockThatFitsMayBePlaced() {
		assertNull(PlaceRules.refusal(new Place("dirt", null, false, true, false, false, null)));
	}

	@Test
	void aPlaceThatIsTakenIsRefused() {
		assertEquals("stone is already there", PlaceRules.refusal(new Place("dirt", "stone", false, false, false, false, null)));
	}

	@Test
	void aPlaceOutsideTheWorldIsRefused() {
		assertEquals("that is outside the world", PlaceRules.refusal(new Place("dirt", null, true, true, false, false, null)));
	}

	@Test
	void aBlockDoesNotGoWhereThePlayerStands() {
		assertEquals("you are standing in that place", PlaceRules.refusal(new Place("dirt", null, false, false, true, false, null)));
	}

	@Test
	void aBlockThatFitsAroundTheBodyMayBePlaced() {
		assertNull(PlaceRules.refusal(new Place("torch", null, false, true, true, false, null)));
	}

	@Test
	void aBlockThatDoesNotHoldIsRefused() {
		assertEquals("torch does not hold there; it may need a certain block below or beside it",
			PlaceRules.refusal(new Place("torch", null, false, false, false, false, null)));
	}

	@Test
	void aMobInThePlaceMayGoAway() {
		assertNull(PlaceRules.refusal(new Place("dirt", null, false, false, false, true, null)));
	}

	@Test
	void whatWouldFallOnThePlayerIsRefused() {
		assertEquals("gravel at 1,2,3 would fall on you", PlaceRules.refusal(new Place("dirt", null, false, true, false, false, GRAVEL)));
	}

	@Test
	void theFirstRuleThatAppliesIsTheReason() {
		assertEquals("stone is already there", PlaceRules.refusal(new Place("dirt", "stone", true, false, true, true, GRAVEL)));
		assertEquals("that is outside the world", PlaceRules.refusal(new Place("dirt", null, true, false, true, true, GRAVEL)));
		assertEquals("you are standing in that place", PlaceRules.refusal(new Place("dirt", null, false, false, true, true, GRAVEL)));
	}
}
