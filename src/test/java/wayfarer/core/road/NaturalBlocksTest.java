package wayfarer.core.road;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NaturalBlocksTest {
	@Test
	void whatPlayersBuildWithIsNotNatural() {
		assertTrue(NaturalBlocks.ALL.contains("stone"));
		for (String id : new String[] {"cobblestone", "oak_planks", "obsidian", "raw_iron_block"}) assertFalse(NaturalBlocks.ALL.contains(id), id);
	}
}
