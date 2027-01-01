package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.breaking.ToolChoice.Outcome;
import wayfarer.core.building.BlockLines.Block;
import wayfarer.core.building.TearRules.Kind;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;
import wayfarer.core.road.NaturalBlocks;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TearRulesTest {
	private static final Kind PLANKS = new Kind("oak_planks", null, false, false, null);
	private static final Kind DIRT = new Kind("dirt", null, true, false, null);
	private static final Kind CHEST = new Kind("chest", null, false, true, null);
	private static final Kind PORTAL = new Kind("nether_portal", null, false, false, null);
	private static final Kind ICE = new Kind("ice", null, false, false, null);
	private static final Kind WATER = new Kind("water", "water", false, false, null);
	private static final Kind STAIRS_IN_WATER = new Kind("oak_stairs", "water", false, false, null);
	private static final String AGAIN = ", then call tear_down again with the same arguments";

	@Test
	void whatSomebodyHasPlacedGoes() {
		assertNull(TearRules.stays(PLANKS, null, null, false));
		assertNull(TearRules.stays(PLANKS, null, null, true));
	}

	@Test
	void whatTheWorldMakesStaysUnlessTheAiSaysSo() {
		assertEquals("the world itself makes blocks of this kind, and natural=true is not set", TearRules.stays(DIRT, null, null, false));
		assertNull(TearRules.stays(DIRT, null, null, true));
	}

	@Test
	void whatCanHaveSomethingInItStaysAlways() {
		for (boolean natural : new boolean[] {false, true}) assertEquals("it can have something in it", TearRules.stays(CHEST, null, null, natural));
	}

	@Test
	void waterAndLavaStayAndWhatHoldsThemBack() {
		assertEquals("tear_down takes away no water", TearRules.stays(WATER, "water", null, true));
		assertEquals("water is in it, which would flow out", TearRules.stays(STAIRS_IN_WATER, null, null, false));
		assertEquals("lava is beside it, which would flow out", TearRules.stays(PLANKS, "lava", null, false));
		assertEquals("water would be left in its place, which would flow out", TearRules.stays(ICE, null, "water", false));
		assertEquals("water is beside it, which would flow out", TearRules.stays(ICE, "water", "water", false));
	}

	@Test
	void whatWouldBeWastedStays() {
		String why = LevelRules.wrongTool(Outcome.NO_DROP, "wooden_pickaxe");
		assertEquals(why, TearRules.stays(new Kind("cobblestone", null, false, false, why), null, null, false));
	}

	@Test
	void whatTheGameDoesNotKnowStays() {
		assertEquals("the game does not know from here what is there", TearRules.stays(new Kind("void_air", null, false, false, null), null, null, false));
	}

	@Test
	void theBlockUnderTheFeetGoesOnlyWithAFloorRightBelow() {
		Pos under = new Pos(0, 65, 0);
		assertFalse(TearRules.mayBreakUnderFeet(TestGrid.flat(-1, 1, 63), under));
		assertTrue(TearRules.mayBreakUnderFeet(TestGrid.flat(-1, 1, 64), under));
		assertFalse(TearRules.mayBreakUnderFeet(TestGrid.flat(-1, 1, 63).set(0, 64, 0, Cell.HARMFUL), under));
	}

	@Test
	void theLightOfAPortalGoesOnlyWithItsFrame() {
		assertTrue(TearRules.isPortal("nether_portal"));
		assertFalse(TearRules.isPortal("obsidian"));
		assertEquals("nothing breaks it, but it goes with the frame that it is in", TearRules.stays(PORTAL, null, null, true));
	}

	@Test
	void anIdThatIsNoBlockIsRefused() {
		assertNull(TearRules.unknown(List.of()));
		assertEquals("ERR INVALID_ARGUMENT | there is no block cobbelstone, stick | hint=write the id of the block, as inspect_area tells it",
			TearRules.unknown(List.of("cobbelstone", "stick")).text());
	}

	@Test
	void moreThanTheLimitCannotBeTakenDownAtOnce() {
		assertNull(TearRules.tooMany(4_000));
		assertEquals("ERR INVALID_ARGUMENT | there are 4001 blocks to take down, and at most 4000 are allowed in one call | hint=name a part of them first, such as one storey,"
			+ " and the next part when that is gone", TearRules.tooMany(4_001).text());
	}

	@Test
	void whatKeepsABlockThereIsToldFirstAndWhatStaysOnPurposeLast() {
		assertEquals(0, rank(null));
		assertEquals(0, rank(TearRules.lastWay()));
		assertEquals(1, rank(LevelRules.carriesOthers()));
		assertEquals(2, rank(TearRules.stays(PORTAL, null, null, false)));
		assertEquals(3, rank(TearRules.stays(CHEST, null, null, false)));
		assertEquals(4, rank(TearRules.stays(DIRT, null, null, false)));
	}

	private static int rank(String why) {
		return TearRules.rank(new Block(new Pos(0, 64, 0), "stone", why));
	}

	@Test
	void theNextStepFitsTheReason() {
		String fluid = "place a block such as dirt into that water or lava with place_block" + AGAIN + ", or leave it there";
		assertHint("call goto to a place beside them" + AGAIN, TearRules.stays(new Kind("void_air", null, false, false, null), null, null, false));
		assertHint("take out what is in it, then break it with break_block; or leave it there", TearRules.stays(CHEST, null, null, false));
		assertHint("leave what belongs to the ground or to a tree; to take down the others, call tear_down with natural=true and lines for only these",
			TearRules.stays(DIRT, null, null, false));
		assertHint(fluid, TearRules.stays(WATER, null, null, true));
		assertHint(fluid, TearRules.stays(STAIRS_IN_WATER, null, null, false));
		assertHint(fluid, TearRules.stays(PLANKS, "water", null, false));
		assertHint("take it up with break_block and enchantment=silk_touch, which leaves no water, or leave it there", TearRules.stays(ICE, null, "water", false));
		assertHint("name the obsidian of its frame in blocks as well and call tear_down again", TearRules.stays(PORTAL, null, null, false));
		assertHint("craft a wooden_shovel or a better one" + AGAIN + ", or leave it there", LevelRules.wrongTool(Outcome.NO_DROP, "wooden_shovel"));
		assertHint("go on with something else; when that has gone away, call tear_down again with the same arguments", LevelRules.inFront("villager at 1,64,0", true));
		assertHint("when nobody needs that, name it in blocks as well and call tear_down again; otherwise leave both there", "wall_torch at 1,64,0" + NaturalBlocks.GOES_WITH_IT);
		assertHint("call goto to a place beside the highest one" + AGAIN, LevelRules.carriesOthers());
		assertHint("call goto to a place on the ground beside the lowest of them" + AGAIN + ", or leave it there", TearRules.lastWay());
		assertHint("call goto to a place on the ground beside the lowest of them" + AGAIN + ", or leave it there", TearRules.holdsYou());
		assertHint("call goto to a place beside it" + AGAIN, LevelRules.outOfReach(3, 0, 3));
		assertHint("get 3 more blocks such as dirt or cobblestone to stand on" + AGAIN, LevelRules.outOfReach(3, 6, 3));
		assertNull(TearRules.hint("the server put stone at 1,64,0 back"));
	}

	private static void assertHint(String hint, String why) {
		assertEquals(hint, TearRules.hint(why), why);
	}
}
