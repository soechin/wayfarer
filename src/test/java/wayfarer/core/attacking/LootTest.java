package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.breaking.Drops;
import wayfarer.core.breaking.Drops.Item;
import wayfarer.core.result.Kv;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LootTest {
	private static final int LATE = Drops.NOTHING_TICKS + 1;
	private final Loot loot = new Loot(List.of(item(1, "bone", 2, 5, true)));

	@Test
	void waitsForWhatComesLate() {
		assertTrue(loot.isComing(List.of(), Drops.NOTHING_TICKS));
		assertFalse(loot.isComing(List.of(), LATE));
	}

	@Test
	void waitsUntilItLies() {
		assertTrue(loot.isComing(List.of(item(2, "beef", 1, 5, false)), LATE));
		assertFalse(loot.isComing(List.of(item(2, "beef", 1, 5, true)), LATE));
	}

	@Test
	void doesNotWaitForWhatWasThereBefore() {
		assertFalse(loot.isComing(List.of(item(1, "bone", 2, 5, false)), LATE));
	}

	@Test
	void doesNotWaitLongerForWhatNeverLies() {
		List<Item> floating = List.of(item(2, "beef", 1, 5, false));
		assertTrue(loot.isComing(floating, Drops.MAX_TICKS));
		assertFalse(loot.isComing(floating, Drops.MAX_TICKS + 1));
	}

	@Test
	void tellsOnlyWhatHasCome() {
		List<Item> items = List.of(item(1, "bone", 2, 5, true), item(2, "beef", 2, 6, true), item(3, "leather", 1, 7, true), item(4, "beef", 1, 8, true));
		assertEquals(List.of("beef n=3 pos=6,64,0 others=8,64,0", "leather pos=7,64,0"), loot.lines(items));
	}

	@Test
	void countsWhatWasAddedToAStack() {
		assertEquals(List.of("bone n=3 pos=5,64,0"), loot.lines(List.of(item(1, "bone", 5, 5, true))));
	}

	@Test
	void inShortItNamesKindsAndPlaces() {
		List<Item> items = List.of(item(2, "beef", 2, 6, true), item(3, "leather", 1, 7, true), item(4, "beef", 1, 7, true));
		assertEquals("attacked drops=beef,leather pos=6,64,0 others=7,64,0", loot.addTo(Kv.of("attacked"), items).toString());
	}

	@Test
	void inShortNothingIsLeftOut() {
		assertEquals("attacked", loot.addTo(Kv.of("attacked"), List.of(item(1, "bone", 2, 5, true))).toString());
	}

	private static Item item(int entity, String kind, int count, int x, boolean lies) {
		return new Item(entity, kind, count, x + 0.5, 64, 0.5, lies, false);
	}
}
