package wayfarer.core.breaking;

import org.junit.jupiter.api.Test;
import wayfarer.core.breaking.Drops.Item;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DropsTest {
	private Drops drops = new Drops(List.of());

	@Test
	void aNewItemIsADrop() {
		drops.look(List.of(flying(1, "coal", 1)));
		drops.look(List.of(lying(1, "coal", 1, 5)));
		assertEquals(List.of("coal pos=5,64,0"), lines(0));
	}

	@Test
	void whatLayThereBeforeIsNoDrop() {
		drops = new Drops(List.of(lying(1, "coal", 7, 5), lying(2, "stick", 1, 5)));
		drops.look(List.of(lying(1, "coal", 7, 5), lying(2, "stick", 1, 5), lying(3, "coal", 2, 6)));
		assertEquals(List.of("coal n=2 pos=6,64,0"), lines(0));
		assertEquals(List.of(lying(3, "coal", 2, 6)), drops.left());
	}

	@Test
	void countsADropThatWentIntoAnItemLyingThereBefore() {
		drops = new Drops(List.of(lying(1, "coal", 7, 5)));
		assertEquals(0, drops.added(lying(1, "coal", 7, 5)));
		assertEquals(2, drops.added(lying(1, "coal", 9, 5)));
		drops.look(List.of(lying(1, "coal", 9, 5)));
		assertEquals(List.of("coal n=2 pos=5,64,0"), lines(0));
	}

	@Test
	void whatIsPickedUpIsNotListed() {
		drops.look(List.of(lying(1, "coal", 3, 5), lying(2, "coal", 1, 6)));
		drops.look(List.of(lying(2, "coal", 1, 6)));
		assertEquals(List.of("coal pos=6,64,0"), lines(3));
		assertEquals(List.of(lying(2, "coal", 1, 6)), drops.left());
		drops.look(List.of());
		assertEquals(List.of(), lines(4));
		assertEquals(List.of(), drops.left());
	}

	@Test
	void namesEveryPlaceOfAKindOnce() {
		drops.look(List.of(lying(1, "coal", 3, 5), lying(2, "stick", 1, 5), lying(3, "coal", 2, 6), lying(4, "coal", 1, 5), lying(5, "coal", 1, 7)));
		assertEquals(List.of("coal n=7 pos=5,64,0 others=6,64,0;7,64,0", "stick pos=5,64,0"), lines(0));
	}

	@Test
	void aLineOfItsOwnTellsKindNumberAndPlaces() {
		assertEquals("coal n=3 pos=5,64,0 others=6,64,0", Drops.line("coal", 3, List.of(lying(1, "coal", 2, 5), lying(2, "coal", 1, 6))));
		assertEquals("coal pos=5,64,0", Drops.line("coal", 1, List.of(lying(1, "coal", 1, 5))));
	}

	@Test
	void thoseWithDifferentReasonsAreInDifferentLines() {
		drops.look(List.of(lying(1, "coal", 3, 5), lying(2, "coal", 2, 6), lying(3, "coal", 1, 7)));
		assertEquals(List.of("coal n=4 pos=5,64,0 others=7,64,0 why=\"no way\"", "coal n=2 pos=6,64,0"),
			drops.lines(_ -> 0, item -> item.entity() == 2 ? null : "no way"));
	}

	@Test
	void whatHasBurntIsToldApartFromWhatWasPickedUp() {
		drops.look(List.of(flying(1, "coal", 2), burning(2, "coal", 1), burning(3, "stick", 3)));
		assertFalse(drops.isUnclear());
		drops.look(List.of(lying(1, "coal", 2, 5), burning(3, "stick", 3)));
		drops.look(List.of(lying(1, "coal", 2, 5)));
		for (int i = 0; i < Drops.NOTHING_TICKS; i++) {
			assertTrue(drops.isUnclear(), "the inventory may still tell that the player has it");
			drops.look(List.of(lying(1, "coal", 2, 5)));
		}
		assertFalse(drops.isUnclear());
		assertEquals(List.of("coal n=2 pos=5,64,0", "coal why=\"it has burnt in lava or fire\"", "stick n=3 why=\"it has burnt in lava or fire\""), lines(0));
	}

	@Test
	void whatIsGoneMayBeInTheInventoryALittleLater() {
		drops.look(List.of(lying(1, "coal", 1, 5)));
		assertFalse(drops.isUnclear());
		for (int i = 0; i < Drops.NOTHING_TICKS; i++) {
			drops.look(List.of());
			assertTrue(drops.isUnclear());
		}
		drops.look(List.of());
		assertFalse(drops.isUnclear());
	}

	@Test
	void whatThePlayerCatchesOverLavaHasNotBurnt() {
		drops.look(List.of(burning(1, "coal", 3)));
		drops.look(List.of());
		assertEquals(List.of(), lines(3));
		assertEquals(List.of("coal n=2 why=\"it has burnt in lava or fire\""), lines(1));
		assertEquals(List.of(), lines(5), "when they have got others as well");
	}

	@Test
	void whatIsAboutToBurnButStillThereHasNotBurnt() {
		drops.look(List.of(burning(1, "coal", 1)));
		assertEquals(List.of("coal pos=0,65,0"), lines(0));
	}

	/** @param got how many of each kind the player has picked up */
	private List<String> lines(int got) {
		return drops.lines(_ -> got, _ -> null);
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
