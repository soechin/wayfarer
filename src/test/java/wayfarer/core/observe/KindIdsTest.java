package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.Kv;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class KindIdsTest {
	@Test
	void idsAreSeparatedByCommas() {
		assertEquals(List.of("iron_ore", "deepslate_iron_ore"), KindIds.parse(" iron_ore, minecraft:deepslate_iron_ore ,"));
	}

	@Test
	void anIdOfAnotherModKeepsItsNamespace() {
		assertEquals(List.of("stone", "other:stone"), KindIds.parse("stone,other:stone"));
	}

	@Test
	void whatIsNamedTwiceCountsOnce() {
		assertEquals(List.of("lava", "water"), KindIds.parse("lava,water,minecraft:lava"));
	}

	@Test
	void asManyAsAllowedAreFine() {
		assertNull(KindIds.refusal(KindIds.MAX, "block", "stone"));
	}

	@Test
	void moreAreRefused() {
		assertEquals("ERR INVALID_ARGUMENT | these are 9 kinds of blocks | hint=name at most 8 in one call, and the others in the next",
			KindIds.refusal(KindIds.MAX + 1, "block", "stone").text());
	}

	@Test
	void whatIsMissingComesLast() {
		assertEquals("OK r=64\n- lava pos=1,2,3\nnot_found blocks=spawner,clay",
			KindIds.found(Kv.of("OK").put("r", 64), List.of("lava pos=1,2,3"), "blocks", List.of("spawner", "clay")).text());
	}

	@Test
	void whenAPartOfTheAreaIsUnknownTheNextStepIsToLookAgain() {
		assertEquals("OK r=64 partly_loaded=true hint=\"a part of the area is still unknown: when nothing here fits, call find_blocks again; when it still says so, go 30 blocks on with goto in the direction in"
			+ " which you want to look, then call it again\"", KindIds.partlyLoaded(Kv.of("OK").put("r", 64), "find_blocks").toString());
	}

	@Test
	void nothingIsSaidOfWhatIsMissingWhenAllAreThere() {
		assertEquals("OK r=64\n- lava pos=1,2,3", KindIds.found(Kv.of("OK").put("r", 64), List.of("lava pos=1,2,3"), "blocks", List.of()).text());
	}
}
