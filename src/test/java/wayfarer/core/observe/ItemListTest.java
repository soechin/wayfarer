package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.ItemList.Item;
import wayfarer.core.observe.ItemList.Place;

import java.util.List;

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
}
