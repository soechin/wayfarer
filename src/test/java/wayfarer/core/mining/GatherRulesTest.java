package wayfarer.core.mining;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GatherRulesTest {
	private static final String ONLY = "ERR NOT_ALLOWED | without x, y and z, mine takes only what the ground and the rock are made of and what drops something, such as stone,"
		+ " dirt, sand, gravel and clay, not ";

	@Test
	void groundAndRockAreGathered() {
		for (String id : List.of("stone", "deepslate", "dirt", "grass_block", "sand", "gravel", "clay", "netherrack")) {
			assertNull(GatherRules.refusal(id, false), id);
			assertNull(GatherRules.refusal(id, true), id);
		}
	}

	@Test
	void oreAndTreesTakeThePlaceOfABlock() {
		assertEquals("ERR NOT_ALLOWED | mine takes iron_ore as a whole vein or tree, and needs the place of one block of it | hint=call find_blocks with"
			+ " blocks=iron_ore, then call mine with the x, y and z of one of them and count", GatherRules.refusal("iron_ore", false).text());
		assertEquals("mine takes oak_log as a whole vein or tree, and needs the place of one block of it", GatherRules.refusal("oak_log", false).reason());
	}

	@Test
	void otherBlocksAndThoseThatDropNothingAreNotGathered() {
		for (String id : List.of("melon", "oak_planks", "powder_snow")) {
			assertEquals(ONLY + id + " | hint=call break_block for each block of it", GatherRules.refusal(id, false).text());
		}
	}

	@Test
	void whatDropsOnlyWithSilkTouchTakesSuchATool() {
		assertEquals("ERR NOT_ALLOWED | packed_ice drops nothing without silk touch | hint=when you carry a tool with silk_touch, call mine with block=packed_ice"
			+ " and enchantment=silk_touch", GatherRules.refusal("packed_ice", false).text());
		assertNull(GatherRules.refusal("packed_ice", true));
		assertEquals(Set.of("packed_ice"), GatherRules.alike("packed_ice"));
	}

	@Test
	void whatNeverDropsAnythingIsNotGatheredWithSilkTouchEither() {
		assertEquals(ONLY + "powder_snow | hint=call break_block for each block of it", GatherRules.refusal("powder_snow", true).text());
	}

	@Test
	void whatDropsTheSameIsTakenTogether() {
		assertEquals(Set.of("dirt", "grass_block", "podzol", "mycelium"), GatherRules.alike("dirt"));
		assertEquals(GatherRules.alike("dirt"), GatherRules.alike("grass_block"));
		assertEquals(Set.of("stone"), GatherRules.alike("stone"));
	}

	@Test
	void forWhatRockDropsTheRockIsNamed() {
		assertEquals(ONLY + "cobblestone | hint=call mine with block=stone, which drops cobblestone", GatherRules.refusal("cobblestone", false).text());
		assertEquals(ONLY + "cobbled_deepslate | hint=call mine with block=deepslate, which drops cobbled_deepslate", GatherRules.refusal("cobbled_deepslate", false).text());
	}
}
