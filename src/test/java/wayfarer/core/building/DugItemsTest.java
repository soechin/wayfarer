package wayfarer.core.building;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DugItemsTest {
	@Test
	void whatAlwaysDropsTheSameIsKnown() {
		assertEquals(Optional.of("cobblestone"), DugItems.of("stone"));
		assertEquals(Optional.of("dirt"), DugItems.of("grass_block"));
		assertEquals(Optional.of("sand"), DugItems.of("sand"));
		assertEquals(Optional.of("raw_iron"), DugItems.of("deepslate_iron_ore"));
		assertEquals(Optional.of("oak_log"), DugItems.of("oak_log"));
	}

	@Test
	void whatDropsNowThisAndNowThatIsNot() {
		for (String id : new String[] {"gravel", "clay", "oak_leaves", "short_grass", "poppy"}) assertEquals(Optional.empty(), DugItems.of(id), id);
	}

	@Test
	void whatSomebodyHasPlacedDropsTheItemThatPlacesIt() {
		assertEquals(Optional.of("torch"), DugItems.of("wall_torch", "torch"));
		assertEquals(Optional.of("cobblestone"), DugItems.of("stone", "stone"), "natural blocks are as above");
		assertEquals(Optional.empty(), DugItems.of("bookshelf", "bookshelf"), "books");
		assertEquals(Optional.empty(), DugItems.of("potted_poppy", "air"), "a pot and a poppy");
	}

	@Test
	void glassAndTheLightOfAPortalDropNothing() {
		for (String id : new String[] {"glass", "glass_pane", "red_stained_glass", "red_stained_glass_pane", "cake", "nether_portal"}) assertTrue(DugItems.isLost(id), id);
		assertFalse(DugItems.isLost("tinted_glass"));
	}

	@Test
	void whatAnEarlierCallHasLeftIsPickedUpBeforeItVanishes() {
		assertFalse(DugItems.vanishesSoon(0));
		assertFalse(DugItems.vanishesSoon(WorkProgress.MAX_TICKS - 1), "a call that can finish the work is not held up");
		assertTrue(DugItems.vanishesSoon(WorkProgress.MAX_TICKS));
	}

	@Test
	void someBlocksDropMoreThanOne() {
		assertEquals(1, DugItems.count(Map.of("type", "bottom")));
		assertEquals(2, DugItems.count(Map.of("type", "double")));
		assertEquals(3, DugItems.count(Map.of("candles", "3")));
		assertEquals(4, DugItems.count(Map.of("pickles", "4")));
	}
}
