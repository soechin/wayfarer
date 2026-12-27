package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.ToolResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PickUpTest {
	private static final ToolResult DONE = ToolResult.ok("OK broke=stone pos=1,2,3");

	@Test
	void theFirstReasonThatHoldsIsTold() {
		assertEquals("there is no room for it in the inventory", PickUp.why(false, false, false));
		assertEquals("there is no safe way there and back", PickUp.why(true, false, false));
		assertEquals("the time for one call was over", PickUp.why(true, true, false));
		assertEquals("you did not get to it", PickUp.why(true, true, true));
	}

	@Test
	void whatThePlayerHasGotIsToldApartFromWhatStillLiesThere() {
		assertEquals("OK broke=stone pos=1,2,3 you=4,5,6\ngot\n- raw_iron n=1\ndrops\n- cobblestone pos=1,1,1",
			PickUp.told(DONE, "4,5,6", List.of("raw_iron n=1"), List.of("cobblestone pos=1,1,1")));
	}

	@Test
	void itSaysWhenNothingWasGot() {
		assertEquals("OK broke=stone pos=1,2,3\ngot none=true", PickUp.told(DONE, null, List.of(), List.of()));
	}

	@Test
	void whatMakesNothingDropTellsOnlyWhereThePlayerIs() {
		assertEquals("OK broke=stone pos=1,2,3", PickUp.told(DONE, null));
		assertEquals("OK broke=stone pos=1,2,3 you=4,5,6", PickUp.told(DONE, "4,5,6"));
	}
}
