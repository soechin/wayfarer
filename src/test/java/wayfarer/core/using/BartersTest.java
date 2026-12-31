package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.ItemList.Item;
import wayfarer.core.observe.ItemList.Place;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.GiftProgress.Open;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BartersTest {
	private static final ToolResult PAUSED = ToolResult.error(ErrorCode.PAUSED, "paused", "wait");

	private final Barters barters = new Barters();

	@Test
	void listsWhatThePlayerGotAndWhereTheRestIs() {
		give(3);
		barters.items().carried(item("iron_nugget", 12));
		barters.items().lies(item("obsidian", 1), 0, "1,2,3");
		barters.items().carried(item("iron_nugget", 20));
		assertEquals("OK given=3 left=5\n- iron_nugget n=32\n- obsidian pos=1,2,3", barters.told(5, null, null).text());
	}

	@Test
	void whatThePlayerGotOnlyAPartOfIsOneAllTheSame() {
		give(4);
		barters.items().lies(item("iron_nugget", 12), 4, "1,2,3");
		barters.items().lost(item("gravel", 9), 8);
		barters.items().carried(item("iron_nugget", 20));
		barters.items().coming(item("string", 5), 5);
		assertEquals("OK given=4 left=0\n- iron_nugget n=24\n- gravel n=8\n- string n=5\n- iron_nugget n=8 pos=1,2,3\n- gravel lost=true", barters.told(0, null, null).text());
	}

	@Test
	void whatBecameOfItCanBeToldAnew() {
		give(1);
		barters.items().lies(item("iron_nugget", 12), 4, "1,2,3");
		barters.items().clear();
		assertEquals("OK given=1 left=0 for_nothing=1", barters.told(0, null, null).text());
		barters.items().carried(item("iron_nugget", 12));
		assertEquals("OK given=1 left=0\n- iron_nugget n=12", barters.told(0, null, null).text());
	}

	@Test
	void saysHowManyBroughtNothing() {
		give(3);
		barters.items().carried(item("string", 4));
		assertEquals("OK given=3 left=0 for_nothing=2 stopped=no_gold hint=\"get more\"\n- string n=4", barters.told(0, "no_gold", "get more").text());
	}

	@Test
	void anErrorBeforeAnythingWasGivenStaysAsItIs() {
		assertEquals("ERR PAUSED | paused | hint=wait", barters.addTo(PAUSED, Open.NOTHING).text());
	}

	@Test
	void anErrorSaysWhatWasGivenAndThrown() {
		give(2);
		barters.items().carried(item("string", 4));
		barters.items().coming(item("gravel", 9), 0);
		assertEquals("ERR PAUSED | paused; given so far: 2 gold_ingot, for string n=4, gravel n=9 coming=true | hint=wait",
			barters.addTo(PAUSED, Open.NOTHING).text());
	}

	@Test
	void anErrorSaysThatThePiglinStillLooksAtTheLastOne() {
		give(1);
		assertEquals("ERR PAUSED | paused; given so far: 1 gold_ingot, for nothing; the piglin still looks at the last one, and can throw something"
			+ " for it within some seconds | hint=wait", barters.addTo(PAUSED, Open.ANSWER).text());
	}

	@Test
	void anErrorSaysThatThePiglinMayHaveTakenOne() {
		assertEquals("ERR PAUSED | paused; the piglin may have taken one gold_ingot | hint=wait", barters.addTo(PAUSED, Open.TAKING).text());
		give(1);
		barters.items().carried(item("string", 4));
		assertEquals("ERR PAUSED | paused; given so far: 1 gold_ingot, for string n=4; the piglin may have taken one more | hint=wait",
			barters.addTo(PAUSED, Open.TAKING).text());
	}

	private void give(int count) {
		for (int i = 0; i < count; i++) barters.give();
	}

	private static Item item(String id, int count) {
		return new Item(id, count, null, Place.INVENTORY);
	}
}
