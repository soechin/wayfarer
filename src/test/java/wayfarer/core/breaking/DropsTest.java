package wayfarer.core.breaking;

import org.junit.jupiter.api.Test;
import wayfarer.core.breaking.Drops.Item;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DropsTest {
	private final Drops drops = new Drops();

	@Test
	void aNewItemIsADropOnceItLies() {
		assertFalse(drops.watching());
		assertFalse(drops.watch(List.of(flying(1, "coal", 1))));
		assertTrue(drops.watching());
		assertTrue(drops.watch(List.of(lying(1, "coal", 1, 5))));
		assertEquals(List.of("coal pos=5,64,0"), drops.lines());
	}

	@Test
	void withoutAnyItemItWaitsForALateOne() {
		for (int i = 0; i < Drops.NOTHING_TICKS; i++) assertFalse(drops.watch(List.of()));
		assertTrue(drops.watch(List.of()));
		assertEquals(List.of(), drops.lines());
	}

	@Test
	void doesNotWaitLongerForAnItemThatNeverLies() {
		for (int i = 0; i < Drops.MAX_TICKS; i++) assertFalse(drops.watch(List.of(flying(1, "coal", 1))));
		assertTrue(drops.watch(List.of(flying(1, "coal", 1))));
		assertEquals(List.of("coal pos=0,65,0"), drops.lines());
	}

	@Test
	void whatLayThereBeforeIsNotADrop() {
		drops.before(List.of(lying(1, "coal", 7, 5), lying(2, "stick", 1, 5)));
		drops.watch(List.of(lying(1, "coal", 7, 5), lying(2, "stick", 1, 5), lying(3, "coal", 2, 6)));
		assertEquals(List.of("coal n=2 pos=6,64,0"), drops.lines());
	}

	@Test
	void countsADropThatWentIntoAnItemLyingThereBefore() {
		drops.before(List.of(lying(1, "coal", 7, 5)));
		drops.watch(List.of(lying(1, "coal", 9, 5)));
		assertEquals(List.of("coal n=2 pos=5,64,0"), drops.lines());
	}

	@Test
	void countsOnlyTheDropWhenAnOlderItemWentIntoIt() {
		drops.before(List.of(lying(1, "coal", 7, 5)));
		drops.watch(List.of(lying(2, "coal", 27, 6)));
		assertEquals(List.of("coal n=20 pos=6,64,0"), drops.lines());
	}

	@Test
	void anOlderItemPickedUpAtThatMomentHidesASmallerDrop() {
		drops.before(List.of(lying(1, "coal", 7, 5)));
		drops.watch(List.of(lying(2, "coal", 1, 6)));
		assertEquals(List.of(), drops.lines());
	}

	@Test
	void whatIsPickedUpStaysListedWithoutAPlace() {
		drops.watch(List.of(flying(1, "coal", 3)));
		assertTrue(drops.watch(List.of()));
		assertEquals(List.of("coal n=3"), drops.lines());
	}

	@Test
	void countsTheMostThatEverLayThere() {
		drops.watch(List.of(lying(1, "coal", 1, 5)));
		drops.watch(List.of(lying(1, "coal", 1, 5), lying(2, "coal", 2, 6)));
		drops.watch(List.of(lying(2, "coal", 2, 6)));
		assertEquals(List.of("coal n=3 pos=6,64,0"), drops.lines());
	}

	@Test
	void namesEveryPlaceOfAKindOnce() {
		drops.watch(List.of(lying(1, "coal", 3, 5), lying(2, "stick", 1, 5), lying(3, "coal", 2, 6), lying(4, "coal", 1, 5), lying(5, "coal", 1, 7)));
		assertEquals(List.of("coal n=7 pos=5,64,0 others=6,64,0;7,64,0", "stick pos=5,64,0"), drops.lines());
	}

	private static Item lying(int entity, String kind, int count, int x) {
		return new Item(entity, kind, count, x + 0.5, 64, 0.5, true);
	}

	private static Item flying(int entity, String kind, int count) {
		return new Item(entity, kind, count, 0.5, 65.5, 0.5, false);
	}
}
