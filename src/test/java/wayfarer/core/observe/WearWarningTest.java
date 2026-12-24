package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.ItemList.Item;
import wayfarer.core.observe.ItemList.Place;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WearWarningTest {
	private static final int FEW = Durability.LAST_USES;

	private final WearWarning warning = new WearWarning();

	private String see(Item... items) {
		return warning.see(List.of(items));
	}

	private static Item pickaxe(int uses) {
		return new Item("iron_pickaxe", 1, uses, Place.IN_HAND);
	}

	@Test
	void whatIsAboutToBreakIsToldOnce() {
		assertNull(see(pickaxe(FEW + 1)));
		assertEquals("iron_pickaxe is about to break (uses left: " + FEW + ")", see(pickaxe(FEW)));
		assertNull(see(pickaxe(FEW - 1)));
		assertNull(see());
		assertNull(see(pickaxe(FEW - 1)), "in hand again");
	}

	@Test
	void afterARepairItIsToldAgain() {
		see(pickaxe(FEW));
		see(pickaxe(FEW + 1));
		assertEquals("iron_pickaxe is about to break (uses left: 3)", see(pickaxe(3)));
	}

	@Test
	void eachItemIsToldByItself() {
		see(pickaxe(FEW));
		assertEquals("iron_helmet is about to break (uses left: 2)", see(pickaxe(FEW), new Item("iron_helmet", 1, 2, Place.WORN)));
	}

	@Test
	void whatDoesNotWearOutIsNotTold() {
		assertNull(see(new Item("cobblestone", 64, null, Place.IN_HAND)));
	}
}
