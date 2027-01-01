package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.Equipment.Place;
import wayfarer.core.observe.ItemList.Item;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EquipmentTest {
	@Test
	void anEmptyPlaceIsToldAsWell() {
		assertEquals(List.of("main_hand=none", "off_hand=none", "head=none", "chest=none", "legs=none", "feet=none"), Equipment.lines(Map.of()));
	}

	@Test
	void eachPlaceTellsWhatIsThereAndWhatItIsLike() {
		ItemDetails protection = new ItemDetails(null, List.of("protection:4"), "Bob's hat");
		assertEquals(List.of("main_hand=none", "off_hand=torch n=5", "head=iron_helmet uses=160 enchantments=protection:4 name=Bob's_hat", "chest=elytra uses=432",
			"legs=iron_leggings uses=225", "feet=iron_boots uses=195"), Equipment.lines(Map.of(
			Place.OFF_HAND, new Item("torch", 5, null),
			Place.HEAD, new Item("iron_helmet", 1, 160).with(protection),
			Place.CHEST, new Item("elytra", 1, 432),
			Place.LEGS, new Item("iron_leggings", 1, 225),
			Place.FEET, new Item("iron_boots", 1, 195))));
	}

	@Test
	void ofTheMainHandOnlyTheItemIsTold() {
		assertEquals("main_hand=iron_pickaxe", Equipment.lines(Map.of(Place.MAIN_HAND, new Item("iron_pickaxe", 1, 112))).getFirst());
	}
}
