package wayfarer.core.fishing;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.ItemDetails;
import wayfarer.core.observe.ItemList.Item;
import wayfarer.core.observe.ItemList.Place;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GainTest {
	private static final Item EMPTY = item("air", 0, null);

	@Test
	void anItemInAnEmptySlotIsNew() {
		assertEquals(item("cod", 1, null), Gain.first(List.of(rod(64), EMPTY), List.of(rod(63), item("cod", 1, null))));
	}

	@Test
	void soIsMoreOfAStack() {
		assertEquals(item("cod", 1, null), Gain.first(List.of(rod(64), item("cod", 5, null)), List.of(rod(63), item("cod", 6, null))));
	}

	@Test
	void whatFillsUpAStackAndBeginsAnotherIsOne() {
		assertEquals(item("ink_sac", 10, null), Gain.first(List.of(item("ink_sac", 60, null), EMPTY), List.of(item("ink_sac", 64, null), item("ink_sac", 6, null))));
	}

	@Test
	void itIsToldAsItIsInItsSlot() {
		Item bow = new Item("bow", 1, 80, Place.INVENTORY, new ItemDetails(null, Map.of("power", 3), null));
		assertEquals(bow, Gain.first(List.of(item("bow", 1, 300), EMPTY), List.of(item("bow", 1, 300), bow)));
	}

	@Test
	void aRodThatIsCaughtIsNotTakenForTheOneInHand() {
		assertEquals(rod(5), Gain.first(List.of(rod(64), EMPTY), List.of(rod(63), rod(5))));
	}

	@Test
	void whatOnlyChangesItsPlaceIsNotNew() {
		assertNull(Gain.first(List.of(rod(64), item("dirt", 3, null), EMPTY), List.of(item("dirt", 3, null), EMPTY, rod(63))));
	}

	@Test
	void norIsWhatIsUsedUp() {
		assertNull(Gain.first(List.of(rod(64), item("dirt", 3, null)), List.of(rod(63), item("dirt", 2, null))));
	}

	@Test
	void countsHowManyMoreThereAreOfAnItem() {
		List<Item> before = List.of(item("cod", 5, null), EMPTY, item("dirt", 3, null));
		List<Item> now = List.of(item("cod", 4, null), item("cod", 3, null), item("dirt", 1, null));
		assertEquals(2, Gain.of("cod", before, now));
		assertEquals(-2, Gain.of("dirt", before, now));
		assertEquals(0, Gain.of("salmon", before, now));
	}

	private static Item rod(int uses) {
		return item("fishing_rod", 1, uses);
	}

	private static Item item(String id, int count, Integer uses) {
		return new Item(id, count, uses, Place.INVENTORY);
	}
}
