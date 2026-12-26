package wayfarer.core.building;

import org.junit.jupiter.api.Test;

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
	void whatAnEarlierCallHasLeftIsPickedUpBeforeItVanishes() {
		assertFalse(DugItems.vanishesSoon(0));
		assertFalse(DugItems.vanishesSoon(WorkProgress.MAX_TICKS - 1), "a call that can finish the work is not held up");
		assertTrue(DugItems.vanishesSoon(WorkProgress.MAX_TICKS));
	}
}
