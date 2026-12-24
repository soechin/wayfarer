package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.ItemList.Item;
import wayfarer.core.observe.ItemList.Place;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemListTest {
	@Test
	void stacksOfAKindShareALineInTheOrderOfTheFirst() {
		assertEquals(List.of("cobblestone n=87", "stick"), ItemList.lines(List.of(
			new Item("cobblestone", 64, null, Place.INVENTORY),
			new Item("stick", 1, null, Place.INVENTORY),
			new Item("cobblestone", 23, null, Place.INVENTORY))));
	}

	@Test
	void itemsThatWoreOutDifferentlyHaveTheirOwnLines() {
		assertEquals(List.of("iron_pickaxe uses=112", "iron_pickaxe n=2 uses=250"), ItemList.lines(List.of(
			new Item("iron_pickaxe", 1, 112, Place.INVENTORY),
			new Item("iron_pickaxe", 1, 250, Place.INVENTORY),
			new Item("iron_pickaxe", 1, 250, Place.INVENTORY))));
	}

	@Test
	void whatIsInHandCountsWithTheInventory() {
		assertEquals(List.of("torch n=12 in_hand=true"), ItemList.lines(List.of(
			new Item("torch", 5, null, Place.INVENTORY),
			new Item("torch", 7, null, Place.IN_HAND))));
	}

	@Test
	void theOffHandAndWornItemsHaveTheirOwnLines() {
		assertEquals(List.of("torch n=5", "torch n=7 offhand=true", "iron_helmet uses=160 worn=true"), ItemList.lines(List.of(
			new Item("torch", 5, null, Place.INVENTORY),
			new Item("torch", 7, null, Place.OFFHAND),
			new Item("iron_helmet", 1, 160, Place.WORN))));
	}

	@Test
	void detailsComeAfterWhatIsLeftOfIt() {
		assertEquals(List.of("bow uses=300 enchantments=flame:1,power:5 name=Bob's_bow in_hand=true"), ItemList.lines(List.of(
			new Item("bow", 1, 300, Place.IN_HAND).with(new ItemDetails(null, Map.of("power", 5, "flame", 1), "Bob's bow")))));
	}

	@Test
	void itemsWithOtherDetailsHaveTheirOwnLines() {
		ItemDetails healing = new ItemDetails("healing", Map.of(), null);
		assertEquals(List.of("potion n=2 kind=healing", "potion kind=poison", "potion kind=healing name=cure"), ItemList.lines(List.of(
			new Item("potion", 1, null, Place.INVENTORY).with(healing),
			new Item("potion", 1, null, Place.INVENTORY).with(new ItemDetails("poison", Map.of(), null)),
			new Item("potion", 1, null, Place.INVENTORY).with(healing),
			new Item("potion", 1, null, Place.INVENTORY).with(new ItemDetails("healing", Map.of(), "cure")))));
	}

	@Test
	void aNameIsOnlyAWord() {
		assertEquals(List.of("stick name=x_worn_true_-_diamond"), ItemList.lines(List.of(
			new Item("stick", 1, null, Place.INVENTORY).with(new ItemDetails(null, Map.of(), "x worn=true\n- diamond")))));
	}
}
