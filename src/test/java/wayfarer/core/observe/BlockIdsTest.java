package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.BlockIds.Asked;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BlockIdsTest {
	@Test
	void idsAreSeparatedByCommas() {
		assertEquals(List.of("iron_ore", "deepslate_iron_ore"), BlockIds.parse(" iron_ore, minecraft:deepslate_iron_ore ,"));
	}

	@Test
	void anIdOfAnotherModKeepsItsNamespace() {
		assertEquals(List.of("stone", "other:stone"), BlockIds.parse("stone,other:stone"));
	}

	@Test
	void whatIsNamedTwiceCountsOnce() {
		assertEquals(List.of("lava", "water"), BlockIds.parse("lava,water,minecraft:lava"));
	}

	@Test
	void asManyAsAllowedAreFine() {
		assertNull(BlockIds.refusal(Collections.nCopies(BlockIds.MAX, block("stone"))));
	}

	@Test
	void moreAreRefused() {
		assertRefused("these are 9 kinds of blocks | hint=name at most 8 in one call, and the others in the next", Collections.nCopies(BlockIds.MAX + 1, block("stone")));
	}

	@Test
	void noneIsRefused() {
		assertRefused("no block is named | hint=give ids such as iron_ore,deepslate_iron_ore", List.of());
	}

	@Test
	void whatIsNoBlockIsNamed() {
		assertRefused("there is no block wheat_seeds, Stone | hint=write the id of the block, which can differ from that of its item, such as wheat for wheat_seeds",
			List.of(new Asked("wheat_seeds", false, false), block("lava"), new Asked("Stone", false, false)));
	}

	@Test
	void airIsRefused() {
		assertRefused("air is almost everywhere | hint=leave it out; to see which places are air, call inspect_area", List.of(block("lava"), new Asked("cave_air", true, true)));
	}

	private static Asked block(String id) {
		return new Asked(id, true, false);
	}

	private static void assertRefused(String why, List<Asked> asked) {
		assertEquals("ERR INVALID_ARGUMENT | " + why, BlockIds.refusal(asked).text());
	}
}
