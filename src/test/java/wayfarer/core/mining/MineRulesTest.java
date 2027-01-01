package wayfarer.core.mining;

import org.junit.jupiter.api.Test;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.Timber;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MineRulesTest {
	private static final Lode IRON = Lode.of("iron_ore");

	@Test
	void onlyOresAndLogsAreMined() {
		assertEquals("ERR NOT_ALLOWED | with x, y and z, mine takes only ores and the logs of trees, not stone at 1,2,3 | hint=to gather ground"
			+ " or rock such as stone, call mine with block and count; to break this one block, call break_block; to find ores and logs, call find_blocks", MineRules.notLode("stone at 1,2,3").text());
	}

	@Test
	void logsThatMayBeAPartOfABuildingAreLeftAlone() {
		assertEquals("ERR NOT_ALLOWED | no leaves grow on this oak_log, so it may be a part of a building | hint=to get wood, call mine at a log"
			+ " with leaves around it; to take this one all the same, call break_block", MineRules.noTree("oak_log", new Timber(false, null)).text());
		assertEquals("ERR NOT_ALLOWED | oak_planks at 1,2,3 touches this oak_log or a log connected with it, so it may be a part of a building | hint=to get wood, call mine at"
			+ " another tree, which touches nothing that may be built; to take this one all the same, call break_block", MineRules.noTree("oak_log", new Timber(true, "oak_planks at 1,2,3")).text());
		assertNull(MineRules.noTree("oak_log", new Timber(true, null)));
	}

	@Test
	void oreIsNotWastedAndTheToolItNeedsIsNamed() {
		assertEquals("ERR NO_ITEM | with what you carry, iron_ore would break and drop nothing; you need a stone_pickaxe or a better one"
			+ " | hint=craft one first, then call mine again", MineRules.noTool("iron_ore", "stone_pickaxe").text());
		assertEquals("ERR NO_ITEM | with what you carry, iron_ore would break and drop nothing | hint=craft one first, then call mine again",
			MineRules.noTool("iron_ore", null).text());
	}

	@Test
	void aGoodToolThatIsAboutToBreakIsKept() {
		assertEquals("ERR NO_ITEM | the only tool you carry with which iron_ore drops anything is about to break, and one that is enchanted or made of"
			+ " diamond or netherite keeps its last 10 uses for a repair | hint=repair it with anvil, or craft another one, then call mine again", MineRules.wornOut("iron_ore", false).text());
		assertEquals("ERR NO_ITEM | the only tool of those you have chosen with which iron_ore drops anything is about to break, and one that is enchanted or made of"
			+ " diamond or netherite keeps its last 10 uses for a repair | hint=repair it with anvil, or choose another one, then call mine again", MineRules.wornOut("iron_ore", true).text());
	}

	@Test
	void thereMustBeRoomForWhatDrops() {
		assertEquals("ERR NOT_MINED | there is no room for raw_iron in the inventory | hint=make room with drop, then call it again",
			MineRules.noRoom("raw_iron").text());
	}

	@Test
	void nobodyMinesInWater() {
		assertEquals("ERR CANNOT_REACH | you are in water, and mine needs a floor to stand on | hint=call goto to a place on the shore first, then call"
			+ " mine again", MineRules.inWater().text());
	}

	@Test
	void whatWouldFallIntoLavaStays() {
		assertEquals("the raw_iron from it would fall into lava at 1,2,3", MineRules.lost(IRON, "lava at 1,2,3"));
		assertNull(MineRules.lost(IRON, null));
	}

	@Test
	void aLogOutOfReachStaysAndTheReasonTellsWhetherBlocksWouldHelpOrTheWayIsMissing() {
		assertEquals("no place to walk to was found from which you see and reach it, also not on a pillar of 3 blocks", MineRules.tooHigh(false));
		assertEquals("no place to walk to was found from which you see and reach it, and you carry too few blocks to stand on; with 3 blocks such as dirt in the"
			+ " inventory, mine gets higher", MineRules.tooHigh(true));
		assertEquals("no place to walk to was found from which you see and reach it; mine opens no doors, and goes down only where you can jump up again", MineRules.cutOff());
		assertTrue(FloorBlocks.ALL.contains("dirt"), "what the reason names has to be one that the player stands on");
	}
}
