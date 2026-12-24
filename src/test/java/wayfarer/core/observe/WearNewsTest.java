package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.ItemList.Item;
import wayfarer.core.observe.ItemList.Place;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WearNewsTest {
	private static final List<String> NOTHING = List.of();

	private final WearNews news = new WearNews();

	private List<String> takeWith(Item... items) {
		news.see(List.of(items));
		return news.take();
	}

	private static Item helmet(Integer uses) {
		return new Item("iron_helmet", 1, uses, Place.WORN);
	}

	private static Item pickaxe(int uses) {
		return new Item("iron_pickaxe", 1, uses, Place.IN_HAND);
	}

	private static List<String> helmetWearsOut(int uses) {
		return List.of("wearing_out item=iron_helmet uses=" + uses + " worn=true");
	}

	@Test
	void whatIsAboutToBreakIsToldEachTimeItGetsLess() {
		assertEquals(NOTHING, takeWith(helmet(Durability.LAST_USES + 1)));
		assertEquals(helmetWearsOut(Durability.LAST_USES), takeWith(helmet(Durability.LAST_USES)));
		assertEquals(NOTHING, takeWith(helmet(Durability.LAST_USES)));
		assertEquals(helmetWearsOut(Durability.LAST_USES - 1), takeWith(helmet(Durability.LAST_USES - 1)));
	}

	@Test
	void onlyWhatIsLeftNowIsTold() {
		news.see(List.of(helmet(9)));
		news.see(List.of(helmet(8)));
		assertEquals(helmetWearsOut(7), takeWith(helmet(7)));
	}

	@Test
	void afterARepairItIsToldAgain() {
		takeWith(helmet(5));
		assertEquals(NOTHING, takeWith(helmet(9)));
		assertEquals(helmetWearsOut(8), takeWith(helmet(8)));
		news.see(List.of(helmet(100)));
		assertEquals(helmetWearsOut(8), takeWith(helmet(8)));
	}

	@Test
	void aShieldIsInTheOffHand() {
		assertEquals(List.of("wearing_out item=shield uses=4 offhand=true"), takeWith(new Item("shield", 1, 4, Place.OFFHAND)));
	}

	@Test
	void eachItemHasItsOwnLine() {
		assertEquals(List.of("wearing_out item=iron_pickaxe uses=3 in_hand=true", "wearing_out item=iron_helmet uses=5 worn=true"),
			takeWith(pickaxe(3), helmet(5)));
		assertEquals(List.of("wearing_out item=iron_pickaxe uses=2 in_hand=true"), takeWith(pickaxe(2), helmet(5)));
	}

	@Test
	void whatIsPutAwayIsNotToldUntilItIsUsedAgain() {
		takeWith(pickaxe(5));
		assertEquals(NOTHING, takeWith());
		assertEquals(NOTHING, takeWith(pickaxe(5)));
	}

	@Test
	void whatDoesNotWearOutIsNoNews() {
		assertEquals(NOTHING, takeWith(helmet(null)));
	}

	@Test
	void anotherWorldBeginsAnew() {
		takeWith(helmet(5));
		news.forget();
		assertEquals(NOTHING, news.take());
		assertEquals(helmetWearsOut(5), takeWith(helmet(5)));
	}
}
