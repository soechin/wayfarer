package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.ItemList.Item;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemListTest {
	@Test
	void stacksOfAKindShareALineInTheOrderOfTheFirst() {
		assertEquals(List.of("cobblestone n=87", "stick"), ItemList.lines(List.of(
			new Item("cobblestone", 64, null),
			new Item("stick", 1, null),
			new Item("cobblestone", 23, null))));
	}

	@Test
	void itemsThatWoreOutDifferentlyHaveTheirOwnLines() {
		assertEquals(List.of("iron_pickaxe uses=112", "iron_pickaxe n=2 uses=250"), ItemList.lines(List.of(
			new Item("iron_pickaxe", 1, 112),
			new Item("iron_pickaxe", 1, 250),
			new Item("iron_pickaxe", 1, 250))));
	}

	@Test
	void detailsComeAfterWhatIsLeftOfIt() {
		assertEquals(List.of("bow uses=300 enchantments=flame:1,power:5 name=Bob's_bow"), ItemList.lines(List.of(
			new Item("bow", 1, 300).with(new ItemDetails(null, List.of("flame:1", "power:5"), "Bob's bow")))));
	}

	@Test
	void itemsWithOtherDetailsHaveTheirOwnLines() {
		ItemDetails healing = new ItemDetails("healing", List.of(), null);
		assertEquals(List.of("potion n=2 kind=healing", "potion kind=poison", "potion kind=healing name=cure"), ItemList.lines(List.of(
			new Item("potion", 1, null).with(healing),
			new Item("potion", 1, null).with(new ItemDetails("poison", List.of(), null)),
			new Item("potion", 1, null).with(healing),
			new Item("potion", 1, null).with(new ItemDetails("healing", List.of(), "cure")))));
	}

	@Test
	void aNameIsOnlyAWord() {
		assertEquals(List.of("stick name=x_uses_9_-_diamond"), ItemList.lines(List.of(
			new Item("stick", 1, null).with(new ItemDetails(null, List.of(), "x uses=9\n- diamond")))));
	}
}
