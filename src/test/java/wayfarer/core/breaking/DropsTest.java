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
		assertEquals(List.of("coal pos=5,64,0"), lines(0));
	}

	@Test
	void withoutAnyItemItWaitsForALateOne() {
		for (int i = 0; i < Drops.NOTHING_TICKS; i++) assertFalse(watch(List.of()));
		assertTrue(watch(List.of()));
		assertEquals(List.of(), lines(0));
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
		assertEquals(List.of("coal pos=0,65,0"), lines(0));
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
		assertEquals(List.of("coal n=2 pos=6,64,0"), lines(0));
	}

	@Test
	void countsADropThatWentIntoAnItemLyingThereBefore() {
		drops.before(List.of(lying(1, "coal", 7, 5)));
		watch(List.of(lying(1, "coal", 9, 5)));
		assertEquals(List.of("coal n=2 pos=5,64,0"), lines(0));
	}

	@Test
	void countsOnlyTheDropWhenAnOlderItemWentIntoIt() {
		drops.before(List.of(lying(1, "coal", 7, 5)));
		watch(List.of(lying(2, "coal", 27, 6)));
		assertEquals(List.of("coal n=20 pos=6,64,0"), lines(0));
	}

	@Test
	void anOlderItemPickedUpAtThatMomentHidesASmallerDrop() {
		drops.before(List.of(lying(1, "coal", 7, 5)));
		watch(List.of(lying(2, "coal", 1, 6)));
		assertEquals(List.of(), lines(0));
	}

	@Test
	void whatIsPickedUpStaysListedWithoutAPlace() {
		watch(List.of(flying(1, "coal", 3)));
		assertTrue(watch(List.of()));
		assertEquals(List.of("coal n=3"), lines(0));
	}

	@Test
	void countsTheMostThatEverLayThere() {
		watch(List.of(lying(1, "coal", 1, 5)));
		watch(List.of(lying(1, "coal", 1, 5), lying(2, "coal", 2, 6)));
		watch(List.of(lying(2, "coal", 2, 6)));
		assertEquals(List.of("coal n=3 pos=6,64,0"), lines(0));
	}

	@Test
	void namesEveryPlaceOfAKindOnce() {
		watch(List.of(lying(1, "coal", 3, 5), lying(2, "stick", 1, 5), lying(3, "coal", 2, 6), lying(4, "coal", 1, 5), lying(5, "coal", 1, 7)));
		assertEquals(List.of("coal n=7 pos=5,64,0 others=6,64,0;7,64,0", "stick pos=5,64,0"), lines(0));
	}

	@Test
	void whatHasBurntIsToldApartFromWhatWasPickedUp() {
		watch(List.of(flying(1, "coal", 2), burning(2, "coal", 1), burning(3, "stick", 3)));
		watch(List.of(lying(1, "coal", 2, 5), burning(3, "stick", 3)));
		for (int i = 0; i < Drops.NOTHING_TICKS; i++) assertFalse(watch(List.of(lying(1, "coal", 2, 5))), "the inventory may still tell that the player has it");
		assertTrue(watch(List.of(lying(1, "coal", 2, 5))));
		assertEquals(List.of("coal n=2 pos=5,64,0", "coal why=\"it has burnt in lava or fire\"", "stick n=3 why=\"it has burnt in lava or fire\""), lines(0));
	}

	@Test
	void whatThePlayerCatchesOverLavaHasNotBurnt() {
		watch(List.of(burning(1, "coal", 3)));
		watch(List.of());
		assertEquals(List.of("coal n=3"), lines(3));
		assertEquals(List.of("coal", "coal n=2 why=\"it has burnt in lava or fire\""), lines(1));
		assertEquals(List.of("coal n=3"), lines(5), "when they have got others as well");
	}

	@Test
	void whatIsAboutToBurnButStillThereHasNotBurnt() {
		watch(List.of(burning(1, "coal", 1)));
		assertEquals(List.of("coal pos=0,65,0"), lines(0));
	}

	/** @param got how many of each kind the player has picked up */
	private List<String> lines(int got) {
		return drops.lines(_ -> got);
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
