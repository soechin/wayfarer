package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.Equipment.Place;
import wayfarer.core.observe.ItemList.Item;
import wayfarer.core.observe.WearNews.Used;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WearNewsTest {
	private static final List<String> NOTHING = List.of();
	private static final String NEXT = " hint=\"before uses= is 0, repair it with anvil or get another one\"";

	private final WearNews news = new WearNews();

	private List<String> takeWith(Used... items) {
		news.see(List.of(items));
		return news.take();
	}

	/** Of 200 uses, so that 2 are one percent. */
	private static Used helmet(Integer uses) {
		return new Used(new Item("iron_helmet", 1, uses), Place.HEAD, 200);
	}

	private static Used pickaxe(int uses) {
		return new Used(new Item("iron_pickaxe", 1, uses), Place.MAIN_HAND, 200);
	}

	private static List<String> helmetWearsOut(int uses) {
		return List.of("wearing_out item=iron_helmet uses=" + uses + " slot=head" + NEXT);
	}

	@Test
	void itIsToldAtTwentyPercentAtTenAndThenAtEachPercentLess() {
		List<Integer> told = new ArrayList<>();
		for (int uses = 200; uses > 0; uses--) {
			List<String> lines = takeWith(helmet(uses));
			if (lines.equals(helmetWearsOut(uses))) told.add(uses);
			else assertEquals(NOTHING, lines);
		}
		assertEquals(List.of(40, 20, 18, 16, 14, 12, 10, 8, 6, 4, 2), told);
	}

	@Test
	void onlyWhatIsLeftNowIsTold() {
		takeWith(helmet(41));
		news.see(List.of(helmet(40)));
		news.see(List.of(helmet(20)));
		assertEquals(helmetWearsOut(15), takeWith(helmet(15)));
		assertEquals(NOTHING, takeWith(helmet(15)));
	}

	@Test
	void afterARepairItIsToldAgain() {
		takeWith(helmet(10));
		assertEquals(NOTHING, takeWith(helmet(18)));
		assertEquals(helmetWearsOut(16), takeWith(helmet(16)));
		news.see(List.of(helmet(100)));
		assertEquals(helmetWearsOut(16), takeWith(helmet(16)));
	}

	@Test
	void aShieldIsInTheOffHand() {
		assertEquals(List.of("wearing_out item=shield uses=4 slot=off_hand" + NEXT), takeWith(new Used(new Item("shield", 1, 4), Place.OFF_HAND, 336)));
	}

	@Test
	void eachItemHasItsOwnLine() {
		assertEquals(List.of("wearing_out item=iron_pickaxe uses=6 slot=main_hand" + NEXT, "wearing_out item=iron_helmet uses=10 slot=head" + NEXT),
			takeWith(pickaxe(6), helmet(10)));
		assertEquals(List.of("wearing_out item=iron_pickaxe uses=4 slot=main_hand" + NEXT), takeWith(pickaxe(4), helmet(10)));
	}

	@Test
	void whatIsPutAwayIsNotToldUntilItIsUsedAgain() {
		takeWith(pickaxe(10));
		assertEquals(NOTHING, takeWith());
		assertEquals(NOTHING, takeWith(pickaxe(10)));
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
