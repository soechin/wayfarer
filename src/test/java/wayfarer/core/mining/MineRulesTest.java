package wayfarer.core.mining;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MineRulesTest {
	private static final Lode IRON = Lode.of("iron_ore");

	@Test
	void onlyOresAndLogsAreMined() {
		assertEquals("ERR NOT_ALLOWED | mine takes only ores and the logs of trees, not stone at 1,2,3 | hint=find_blocks tells where those are;"
			+ " call break_block for any other block", MineRules.notLode("stone at 1,2,3").text());
	}

	@Test
	void logsWithoutLeavesAreLeftAlone() {
		assertEquals("ERR NOT_ALLOWED | no leaves grow on this oak_log, so it may be a part of a building | hint=look for a tree with leaves, or call"
			+ " break_block for each block that you want", MineRules.noTree("oak_log").text());
	}

	@Test
	void oreIsNotWastedAndTheToolItNeedsIsNamed() {
		assertEquals("ERR NO_ITEM | with what you carry, iron_ore would break and drop nothing; you need a stone_pickaxe or a better one"
			+ " | hint=craft one first, then call mine again", MineRules.noTool(IRON, "stone_pickaxe").text());
		assertEquals("ERR NO_ITEM | with what you carry, iron_ore would break and drop nothing | hint=craft one first, then call mine again",
			MineRules.noTool(IRON, null).text());
	}

	@Test
	void aGoodToolThatIsAboutToBreakIsKept() {
		assertEquals("ERR NO_ITEM | the only tool you carry with which iron_ore drops anything is about to break, and one that is enchanted or made of"
			+ " diamond or netherite keeps its last 10 uses for a repair | hint=repair it with anvil, or craft another one", MineRules.wornOut(IRON).text());
	}

	@Test
	void thereMustBeRoomForWhatDrops() {
		assertEquals("ERR NOT_MINED | there is no room for raw_iron in the inventory | hint=drop or place something you carry first",
			MineRules.noRoom(IRON).text());
	}

	@Test
	void nobodyMinesInWater() {
		assertEquals("ERR CANNOT_REACH | you are in water, and mine needs a floor to stand on | hint=go ashore with goto first", MineRules.inWater().text());
	}

	@Test
	void whatWouldFallIntoLavaStays() {
		assertEquals("the raw_iron from it would fall into lava at 1,2,3", MineRules.lost(IRON, "lava at 1,2,3"));
		assertNull(MineRules.lost(IRON, null));
	}

	@Test
	void aLogOutOfReachStaysAndTheReasonTellsWhetherBlocksWouldHelp() {
		assertEquals("no place to walk to was found from which you see and reach it, also not on a pillar of 3 blocks", MineRules.tooHigh(true));
		assertEquals("no place to walk to was found from which you see and reach it, and you carry no block to stand on, such as cobblestone",
			MineRules.tooHigh(false));
	}
}
