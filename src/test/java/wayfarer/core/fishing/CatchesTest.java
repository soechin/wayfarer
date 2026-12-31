package wayfarer.core.fishing;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.ItemList.Item;
import wayfarer.core.observe.ItemList.Place;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class CatchesTest {
	private final Catches catches = new Catches();

	@Test
	void catchesOfAKindAreCountedTogether() {
		catches.items().carried(item("cod", 1));
		catches.items().carried(item("ink_sac", 10));
		catches.items().carried(item("cod", 1));
		assertEquals("OK caught=3 uses=61\n- cod n=2\n- ink_sac n=10", catches.told(61, null, null).text());
	}

	@Test
	void whatThePlayerDoesNotHaveIsToldForEach() {
		catches.items().lies(item("cod", 1), 0, "1,2,3");
		catches.items().carried(item("cod", 1));
		catches.items().lost(item("salmon", 1), 0);
		catches.items().lies(item("ink_sac", 10), 0, "1,2,4");
		assertEquals("OK caught=4 uses=60\n- cod\n- cod pos=1,2,3\n- salmon lost=true\n- ink_sac n=10 pos=1,2,4", catches.told(60, null, null).text());
	}

	@Test
	void theReplySaysWhyItEndedEarly() {
		assertEquals("OK caught=0 uses=64 stopped=time_up hint=\"go on\"", catches.told(64, "time_up", "go on").text());
	}

	@Test
	void aRodThatDoesNotWearOutHasNoUses() {
		assertEquals("OK caught=0", catches.told(null, null, null).text());
	}

	@Test
	void theReplySaysWhereThereIsNoTreasure() {
		catches.treasure(false);
		assertEquals("OK caught=0 uses=64 treasure=false stopped=time_up hint=\"go on\"", catches.told(64, "time_up", "go on").text());
		catches.treasure(true);
		assertEquals("OK caught=0 uses=64 stopped=time_up hint=\"go on\"", catches.told(64, "time_up", "go on").text());
	}

	@Test
	void anErrorTellsWhatWasCaughtBefore() {
		catches.items().carried(item("cod", 1));
		catches.items().carried(item("cod", 1));
		catches.items().lies(item("salmon", 1), 0, "1,2,3");
		assertEquals("ERR PAUSED | the user paused you while fishing; caught so far: cod n=2, salmon pos=1,2,3"
			+ " | hint=call get_status until it no longer says paused=true, then go on",
			catches.addTo(ToolResult.error(ErrorCode.PAUSED, "the user paused you while fishing")).text());
	}

	@Test
	void itAlsoTellsWhatIsStillOnItsWay() {
		catches.items().carried(item("cod", 1));
		catches.items().coming(item("cod", 1), 0);
		assertEquals("ERR DEAD | you died while fishing; caught so far: cod, cod coming=true | hint=respawn",
			catches.addTo(ToolResult.error(ErrorCode.DEAD, "you died while fishing", "respawn")).text());
	}

	@Test
	void withoutACatchItStaysAsItIs() {
		ToolResult error = ToolResult.error(ErrorCode.NOT_CAUGHT, "the bobber is gone");
		assertSame(error, catches.addTo(error));
	}

	private static Item item(String id, int count) {
		return new Item(id, count, null, Place.INVENTORY);
	}
}
