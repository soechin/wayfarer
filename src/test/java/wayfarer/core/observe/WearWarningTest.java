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
		return warning.see(List.of(items), true);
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
	void whatThePlayerWouldNotSeeIsToldLater() {
		assertNull(warning.see(List.of(pickaxe(FEW)), false));
		assertEquals("iron_pickaxe is about to break (uses left: 7)", see(pickaxe(7)));
		assertNull(warning.see(List.of(pickaxe(FEW + 1)), false));
		assertEquals("iron_pickaxe is about to break (uses left: 3)", see(pickaxe(3)), "a repair counts also when nothing is shown");
	}

	@Test
	void anotherWorldBeginsAnew() {
		see(pickaxe(FEW));
		warning.forget();
		assertEquals("iron_pickaxe is about to break (uses left: 8)", see(pickaxe(8)));
	}

	@Test
	void whatDoesNotWearOutIsNotTold() {
		assertNull(see(new Item("cobblestone", 64, null, Place.IN_HAND)));
	}
}
