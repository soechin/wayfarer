package wayfarer.core.breaking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpecialDropsTest {
	@Test
	void mostBlocksDropWithAnything() {
		assertTrue(SpecialDrops.allow("oak_log", false, false));
	}

	@Test
	void someDropOnlyWithShears() {
		assertTrue(SpecialDrops.allow("vine", true, false));
		assertFalse(SpecialDrops.allow("vine", false, true));
	}

	@Test
	void someDropOnlyWithSilkTouch() {
		assertTrue(SpecialDrops.allow("packed_ice", false, true));
		assertFalse(SpecialDrops.allow("packed_ice", true, false));
	}

	@Test
	void someDropWithEither() {
		assertTrue(SpecialDrops.allow("bush", true, false));
		assertTrue(SpecialDrops.allow("bush", false, true));
		assertFalse(SpecialDrops.allow("bush", false, false));
	}
}
