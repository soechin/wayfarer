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
		assertFalse(watch(List.of(flying(1, "coal", 1))));
		assertTrue(drops.watching());
		assertTrue(watch(List.of(lying(1, "coal", 1, 5))));
		assertEquals(List.of("coal pos=5,64,0"), drops.lines());
	}

	@Test
	void withoutAnyItemItWaitsForALateOne() {
		for (int i = 0; i < Drops.NOTHING_TICKS; i++) assertFalse(watch(List.of()));
		assertTrue(watch(List.of()));
		assertEquals(List.of(), drops.lines());
	}

	@Test
	void waitsWhileThereIsMoreToCome() {
		for (int i = 0; i <= Drops.NOTHING_TICKS; i++) assertFalse(drops.watch(List.of(), true, false));
		for (int i = 0; i < Drops.NOTHING_TICKS; i++) assertFalse(watch(List.of()), "and then for a late item");
		assertFalse(drops.watch(List.of(lying(1, "coal", 1, 5)), true, false), "with an item that lies already");
		assertTrue(watch(List.of(lying(1, "coal", 1, 5))));
	}

	@Test
	void doesNotWaitLongerForWhatNeverComes() {
		for (int i = 0; i < Drops.MAX_TICKS; i++) assertFalse(drops.watch(List.of(), true, false));
		assertTrue(drops.watch(List.of(), true, false));
	}

	@Test
	void doesNotWaitLongerForAnItemThatNeverLies() {
		for (int i = 0; i < Drops.MAX_TICKS; i++) assertFalse(watch(List.of(flying(1, "coal", 1))));
		assertTrue(watch(List.of(flying(1, "coal", 1))));
		assertEquals(List.of("coal pos=0,65,0"), drops.lines());
	}

	@Test
	void waitsUntilThePlayerHasLanded() {
		assertFalse(drops.watch(List.of(lying(1, "coal", 1, 5)), false, true));
		assertTrue(watch(List.of(lying(1, "coal", 1, 5))));
	}

	@Test
	void doesNotWaitLongerForAPlayerWhoNeverLands() {
		for (int i = 0; i < Drops.MAX_TICKS; i++) assertFalse(drops.watch(List.of(), false, true));
		assertTrue(drops.watch(List.of(), false, true));
	}

	@Test
	void whatLayThereBeforeIsNotADrop() {
		drops.before(List.of(lying(1, "coal", 7, 5), lying(2, "stick", 1, 5)));
		watch(List.of(lying(1, "coal", 7, 5), lying(2, "stick", 1, 5), lying(3, "coal", 2, 6)));
		assertEquals(List.of("coal n=2 pos=6,64,0"), drops.lines());
	}

	@Test
	void countsADropThatWentIntoAnItemLyingThereBefore() {
		drops.before(List.of(lying(1, "coal", 7, 5)));
		watch(List.of(lying(1, "coal", 9, 5)));
		assertEquals(List.of("coal n=2 pos=5,64,0"), drops.lines());
	}

	@Test
	void countsOnlyTheDropWhenAnOlderItemWentIntoIt() {
		drops.before(List.of(lying(1, "coal", 7, 5)));
		watch(List.of(lying(2, "coal", 27, 6)));
		assertEquals(List.of("coal n=20 pos=6,64,0"), drops.lines());
	}

	@Test
	void anOlderItemPickedUpAtThatMomentHidesASmallerDrop() {
		drops.before(List.of(lying(1, "coal", 7, 5)));
		watch(List.of(lying(2, "coal", 1, 6)));
		assertEquals(List.of(), drops.lines());
	}

	@Test
	void whatIsPickedUpStaysListedWithoutAPlace() {
		watch(List.of(flying(1, "coal", 3)));
		assertTrue(watch(List.of()));
		assertEquals(List.of("coal n=3"), drops.lines());
	}

	@Test
	void countsTheMostThatEverLayThere() {
		watch(List.of(lying(1, "coal", 1, 5)));
		watch(List.of(lying(1, "coal", 1, 5), lying(2, "coal", 2, 6)));
		watch(List.of(lying(2, "coal", 2, 6)));
		assertEquals(List.of("coal n=3 pos=6,64,0"), drops.lines());
	}

	@Test
	void namesEveryPlaceOfAKindOnce() {
		watch(List.of(lying(1, "coal", 3, 5), lying(2, "stick", 1, 5), lying(3, "coal", 2, 6), lying(4, "coal", 1, 5), lying(5, "coal", 1, 7)));
		assertEquals(List.of("coal n=7 pos=5,64,0 others=6,64,0;7,64,0", "stick pos=5,64,0"), drops.lines());
	}

	@Test
	void whatHasBurntIsToldApartFromWhatWasPickedUp() {
		watch(List.of(flying(1, "coal", 2), burning(2, "coal", 1), burning(3, "stick", 3)));
		watch(List.of(lying(1, "coal", 2, 5), burning(3, "stick", 3)));
		assertTrue(watch(List.of(lying(1, "coal", 2, 5))));
		assertEquals(List.of("coal n=2 pos=5,64,0", "coal why=\"it has burnt in lava or fire\"", "stick n=3 why=\"it has burnt in lava or fire\""), drops.lines());
	}

	@Test
	void whatIsAboutToBurnButStillThereHasNotBurnt() {
		watch(List.of(burning(1, "coal", 1)));
		assertEquals(List.of("coal pos=0,65,0"), drops.lines());
	}

	/** With nothing more to come, and a player who stands. */
	private boolean watch(List<Item> items) {
		return drops.watch(items, false, false);
	}

	private static Item lying(int entity, String kind, int count, int x) {
		return new Item(entity, kind, count, x + 0.5, 64, 0.5, true, false);
	}

	private static Item burning(int entity, String kind, int count) {
		return new Item(entity, kind, count, 0.5, 65.5, 0.5, false, true);
	}

	private static Item flying(int entity, String kind, int count) {
		return new Item(entity, kind, count, 0.5, 65.5, 0.5, false, false);
	}
}
