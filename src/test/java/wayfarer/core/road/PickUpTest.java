package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.breaking.Drops.Item;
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
	void theNewsNamesKindsAndPlacesInOneLine() {
		ToolResult done = ToolResult.ok("attacked by=cow");
		assertEquals("attacked by=cow", PickUp.inShort(done, List.of(), List.of()));
		assertEquals("attacked by=cow got=beef,leather", PickUp.inShort(done, List.of("beef", "leather"), List.of()));
		assertEquals("attacked by=cow got=leather drops=beef,bone pos=6,64,0 others=7,64,0",
			PickUp.inShort(done, List.of("leather"), List.of(item(1, "beef", 6), item(2, "bone", 7), item(3, "beef", 7))));
	}

	private static Item item(int entity, String kind, int x) {
		return new Item(entity, kind, 1, x + 0.5, 64, 0.5, true, false);
	}

	@Test
	void whatMakesNothingDropTellsOnlyWhereThePlayerIs() {
		assertEquals("OK broke=stone pos=1,2,3", PickUp.told(DONE, null));
		assertEquals("OK broke=stone pos=1,2,3 you=4,5,6", PickUp.told(DONE, "4,5,6"));
	}
}
