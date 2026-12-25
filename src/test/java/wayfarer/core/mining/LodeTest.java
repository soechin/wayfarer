package wayfarer.core.mining;

import org.junit.jupiter.api.Test;
import wayfarer.core.road.NaturalBlocks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LodeTest {
	@Test
	void anOreIsTheSameInDeepslate() {
		Lode iron = new Lode("iron_ore", "raw_iron", false);
		assertEquals(iron, Lode.of("iron_ore"));
		assertEquals(iron, Lode.of("deepslate_iron_ore"));
		assertTrue(iron.has("deepslate_iron_ore"));
		assertFalse(iron.has("gold_ore"));
	}

	@Test
	void theLogsOfATreeAreOfOneKind() {
		Lode oak = Lode.of("oak_log");
		assertEquals(new Lode("oak_log", "oak_log", true), oak);
		assertFalse(oak.has("birch_log"));
	}

	@Test
	void everyNaturalOreAndLogIsOne() {
		NaturalBlocks.ALL.stream().filter(id -> id.endsWith("_ore") || id.endsWith("_log")).forEach(id -> assertNotNull(Lode.of(id), id));
		for (String id : new String[] {"nether_gold_ore", "ancient_debris", "crimson_stem"}) assertNotNull(Lode.of(id), id);
	}

	@Test
	void otherBlocksAreNone() {
		for (String id : new String[] {"stone", "deepslate", "raw_iron_block", "oak_planks", "stripped_oak_log", "mushroom_stem", "air"}) assertNull(Lode.of(id), id);
	}

	@Test
	void itGivesWhatIsInItOrWithSilkTouchItself() {
		Lode diamond = Lode.of("diamond_ore");
		assertTrue(diamond.gives("diamond"));
		assertTrue(diamond.gives("deepslate_diamond_ore"));
		assertFalse(diamond.gives("cobblestone"));
	}
}
