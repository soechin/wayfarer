package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.breaking.ToolChoice.Outcome;
import wayfarer.core.building.LevelRules.Around;
import wayfarer.core.building.LevelRules.Kind;
import wayfarer.core.building.LevelRules.Plan;
import wayfarer.core.building.LevelRules.Work;
import wayfarer.core.road.NaturalBlocks;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LevelRulesTest {
	private static final String DOUBT = "glass at 1,2,3 touches it or a log connected with it, so it may be a part of a building";
	private static final Around DRY = new Around(null, null, null);
	private static final Around BY_WATER = new Around(null, "water", null);
	private static final Kind AIR = new Kind("air", null, false, true, false, null);
	private static final Kind STONE = new Kind("stone", null, true, false, true, null);
	private static final Kind GRASS = new Kind("short_grass", null, true, true, false, null);
	private static final Kind POPPY = new Kind("poppy", null, true, false, false, null);
	private static final Kind LOG = new Kind("oak_log", null, true, false, true, null);
	private static final Kind PLANKS = new Kind("oak_planks", null, false, false, true, null);
	private static final Kind CHEST = new Kind("chest", null, false, false, false, null);
	private static final Kind WATER = new Kind("water", "water", false, true, false, null);
	private static final Kind LAVA = new Kind("lava", "lava", false, true, false, null);
	private static final Kind TORCH = new Kind("torch", null, false, false, false, null);
	private static final Kind NOT_KNOWN = new Kind("void_air", null, false, true, false, null);
	private static final String AGAIN = ", then call level_ground again with the same arguments";

	private static void assertPlan(Work work, String why, Plan plan) {
		assertEquals(work, plan.work());
		assertEquals(why, plan.why());
	}

	@Test
	void whatIsNaturalAboveTheFloorIsDug() {
		for (Kind natural : List.of(STONE, GRASS, POPPY, LOG)) assertPlan(Work.DIG, null, LevelRules.above(natural, DRY, false));
		assertPlan(Work.NONE, null, LevelRules.above(AIR, BY_WATER, false));
	}

	@Test
	void whatIsNotNaturalStays() {
		String why = "it is not natural, so somebody may have built it";
		assertPlan(Work.STAY, why, LevelRules.above(PLANKS, DRY, true));
		assertPlan(Work.STAY, why, LevelRules.above(CHEST, DRY, false));
		assertPlan(Work.STAY, why, LevelRules.floor(CHEST, DRY));
	}

	@Test
	void aLogThatMayBeAPartOfABuildingStays() {
		assertPlan(Work.STAY, DOUBT, LevelRules.above(LOG, new Around(DOUBT, null, null), false));
	}

	@Test
	void whatCarriesABuildingStaysDownToTheFloor() {
		Around under = new Around(null, null, "chest");
		assertPlan(Work.STAY, "chest stands on it, which somebody may have built", LevelRules.above(STONE, under, false));
		assertEquals("chest", LevelRules.onTop(CHEST, DRY));
		assertEquals("chest", LevelRules.onTop(STONE, under), "the ground under it carries it, too");
		assertEquals("oak_log", LevelRules.onTop(LOG, new Around(DOUBT, null, null)));
		assertNull(LevelRules.onTop(LOG, DRY));
		assertNull(LevelRules.onTop(AIR, under), "it hangs in the air already");
		assertNull(LevelRules.onTop(WATER, under));
	}

	@Test
	void whatIsBuiltRightAboveTheAreaIsCarriedByItsHighestLayer() {
		assertEquals("oak_planks above the area", LevelRules.rightAbove(PLANKS, null));
		assertEquals("oak_log above the area", LevelRules.rightAbove(LOG, DOUBT));
		for (Kind nobodys : List.of(STONE, LOG, AIR, WATER, NOT_KNOWN)) assertNull(LevelRules.rightAbove(nobodys, null), nobodys.id());
	}

	@Test
	void holesComeFirstWithEnoughBlocksForThem() {
		assertFalse(LevelRules.fillsFirst(64, 0));
		assertTrue(LevelRules.fillsFirst(3, 3));
		assertFalse(LevelRules.fillsFirst(2, 3));
		assertTrue(LevelRules.fillsFirst(8, 40), "as many as are worth a walk");
		assertFalse(LevelRules.fillsFirst(7, 40));
	}

	@Test
	void waterAndLavaAboveTheFloorStay() {
		assertPlan(Work.STAY, "level_ground takes away no water", LevelRules.above(WATER, BY_WATER, false));
		assertPlan(Work.STAY, "level_ground takes away no lava", LevelRules.above(LAVA, DRY, true));
	}

	@Test
	void whatHoldsWaterOrLavaBackStays() {
		assertPlan(Work.STAY, "water is beside it, which would flow out", LevelRules.above(STONE, BY_WATER, false));
		assertPlan(Work.STAY, "lava is beside it, which would flow out", LevelRules.above(STONE, new Around(null, "lava", null), false));
		assertPlan(Work.STAY, "water is beside it, which would flow out", LevelRules.floor(POPPY, BY_WATER));
	}

	@Test
	void whatWouldBeWastedStays() {
		String why = "with what you carry, it would break and drop nothing; it takes a stone_pickaxe or a better one";
		assertEquals(why, LevelRules.wrongTool(Outcome.NO_DROP, "stone_pickaxe"));
		assertEquals("with what you carry, it would break and drop nothing", LevelRules.wrongTool(Outcome.NO_DROP, null));
		assertEquals("the only tool with which it drops anything is about to break", LevelRules.wrongTool(Outcome.WEARS_OUT, "stone_pickaxe"));
		assertNull(LevelRules.wrongTool(Outcome.DROPS, "stone_pickaxe"));
		Kind iron = new Kind("iron_ore", null, true, false, true, why);
		assertPlan(Work.STAY, why, LevelRules.above(iron, DRY, false));
		assertPlan(Work.NONE, null, LevelRules.floor(iron, DRY));
	}

	@Test
	void ofTheGroundOnlyWhatTakesAPickaxeIsNotWasted() {
		assertEquals(LevelRules.wrongTool(Outcome.NO_DROP, "wooden_pickaxe"), LevelRules.wrongToolForGround(Outcome.NO_DROP, "wooden_pickaxe"));
		assertNull(LevelRules.wrongToolForGround(Outcome.DROPS, "wooden_pickaxe"));
		assertNull(LevelRules.wrongToolForGround(Outcome.NO_DROP, "wooden_shovel"), "snow is dug by hand");
		assertNull(LevelRules.wrongToolForGround(Outcome.NO_DROP, null));
	}

	@Test
	void torchesOnTheFloorAreInNobodysWay() {
		assertPlan(Work.NONE, null, LevelRules.above(TORCH, DRY, true));
		assertEquals(Work.STAY, LevelRules.above(TORCH, DRY, false).work());
	}

	@Test
	void whatTheGameDoesNotKnowStays() {
		String why = "the game does not know from here what is there";
		assertPlan(Work.STAY, why, LevelRules.above(NOT_KNOWN, DRY, false));
		assertPlan(Work.STAY, why, LevelRules.floor(NOT_KNOWN, DRY));
		assertFalse(NOT_KNOWN.isNothing());
	}

	@Test
	void holesInTheFloorAreFilledAlsoThoseWithWater() {
		for (Kind hole : List.of(AIR, GRASS, WATER)) assertPlan(Work.FILL, null, LevelRules.floor(hole, BY_WATER));
		assertPlan(Work.STAY, "level_ground places nothing into lava", LevelRules.floor(LAVA, DRY));
	}

	@Test
	void aFloorThatIsThereStaysAsItIs() {
		for (Kind floor : List.of(STONE, PLANKS)) assertPlan(Work.NONE, null, LevelRules.floor(floor, BY_WATER));
		assertPlan(Work.DIG, null, LevelRules.floor(POPPY, DRY));
	}

	@Test
	void whatIsOutOfReachTellsHowManyHelperBlocksItTakes() {
		String way = "no open way leads to a place from which you see and reach it";
		assertEquals(way + ", also not on a pillar of 12 blocks", LevelRules.outOfReach(12, 0, 64));
		assertEquals(way, LevelRules.outOfReach(0, 0, 0));
		assertEquals(way + ", also not on a pillar of 1 block; it takes a pillar of 5 blocks such as dirt, and you carry 1", LevelRules.outOfReach(1, 5, 1));
		assertEquals(way + "; it takes a pillar of 1 block such as dirt, and you carry 0", LevelRules.outOfReach(0, 1, 0));
	}

	@Test
	void theNextStepFitsTheReason() {
		String leave = "when nobody needs it, take it away with break_block" + AGAIN + "; otherwise leave it there";
		String fluid = "place a block such as dirt into that water or lava with place_block" + AGAIN + ", or leave it there";
		assertHint("call goto to a place beside the area" + AGAIN, LevelRules.above(NOT_KNOWN, DRY, false).why());
		assertHint(leave, LevelRules.above(PLANKS, DRY, false).why());
		assertHint(leave, LevelRules.above(LOG, new Around(DOUBT, null, null), false).why());
		assertHint("when nobody needs that, take it away with break_block first" + AGAIN + "; otherwise leave it there", "wall_torch at 1,64,0" + NaturalBlocks.GOES_WITH_IT);
		assertHint("when nobody needs that, take it away with break_block first" + AGAIN + "; otherwise leave it there", "chest stands on it, which somebody may have built");
		assertHint(fluid, LevelRules.above(WATER, DRY, false).why());
		assertHint(fluid, LevelRules.above(STONE, BY_WATER, false).why());
		assertHint(fluid, LevelRules.floor(LAVA, DRY).why());
		assertHint(fluid, BreakRules.refusal(new BreakRules.Block(null, null, false, "water in or beside it", null)));
		assertHint("to dig below that, call level_ground with a smaller height, so that a layer of ground stays under it; when nobody needs it, take it away with break_block first"
			+ AGAIN + "; otherwise leave it there", "oak_planks above the area stands on it, which somebody may have built");
		assertHint("craft a iron_pickaxe or a better one" + AGAIN + ", or leave it there", LevelRules.wrongTool(Outcome.NO_DROP, "iron_pickaxe"));
		assertHint("get a tool with which it drops something" + AGAIN + ", or leave it there", LevelRules.wrongTool(Outcome.NO_DROP, null));
		assertHint("repair that tool, or craft another one like it" + AGAIN + ", or leave it there", LevelRules.wrongTool(Outcome.WEARS_OUT, "iron_pickaxe"));
		assertHint(fluid, LevelRules.below("water"));
		assertHint("call goto to a place beside the highest one" + AGAIN, LevelRules.carriesOthers());
		assertHint("call goto to a place on another side of it, or get as many blocks such as dirt as it is above the ground, to get at it from above" + AGAIN + ", or leave it there",
			LevelRules.inFront("painting at 1,64,0", false));
		assertHint("go on with something else; when that has gone away, call level_ground again with the same arguments", LevelRules.inFront("villager at 1,64,0", true));
		assertHint("leave it there to get out over it, or dig stairs into the ground beside the area with break_block" + AGAIN, LevelRules.lastWayOut());
		assertHint("go on with something else; when they are still there some minutes later, call level_ground again with the same arguments", LevelRules.leaves());
		assertHint("place a block next to it with place_block" + AGAIN, LevelRules.touchesNothing());
		assertHint("call goto to a place beside it" + AGAIN, LevelRules.outOfReach(3, 0, 3));
		assertHint("get 10 more blocks such as dirt or cobblestone to stand on" + AGAIN, LevelRules.outOfReach(2, 12, 2));
		assertHint("get 1 more block such as dirt or cobblestone to stand on" + AGAIN, LevelRules.outOfReach(0, 1, 0));
		assertNull(LevelRules.hint(LevelRules.inTheWay(null)));
		assertEquals("something is in the way of the block for the floor, such as a mob", LevelRules.inTheWay(null));
		assertEquals("Alex at 1,64,0 is in the way of the block for the floor", LevelRules.inTheWay("Alex at 1,64,0"));
	}

	@Test
	void aHoleBelowWaterTellsThatTheWaterIsInTheWay() {
		assertEquals("level_ground takes away no water, and there is some on top of it", LevelRules.below("water"));
	}

	@Test
	void whatIsInFrontOfABlockIsNamed() {
		assertEquals("painting at 1,64,0 is in front of it, wherever you can stand", LevelRules.inFront("painting at 1,64,0", false));
		assertEquals("villager at 1,64,0 does not go away from in front of it", LevelRules.inFront("villager at 1,64,0", true));
	}

	private static void assertHint(String hint, String why) {
		assertEquals(hint, LevelRules.hint(why), why);
	}
}
