package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.building.LevelRules.Around;
import wayfarer.core.building.LevelRules.Kind;
import wayfarer.core.building.LevelRules.Plan;
import wayfarer.core.building.LevelRules.Work;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.NaturalBlocks;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LevelRulesTest {
	private static final Around DRY = new Around(true, null, null);
	private static final Around BY_WATER = new Around(true, "water", null);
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
	void aLogWithoutLeavesStays() {
		assertPlan(Work.STAY, "no leaves grow on it, so it may be a part of a building", LevelRules.above(LOG, new Around(false, null, null), false));
	}

	@Test
	void whatCarriesABuildingStaysDownToTheFloor() {
		Around under = new Around(true, null, "chest");
		assertPlan(Work.STAY, "chest stands on it, which somebody may have built", LevelRules.above(STONE, under, false));
		assertEquals("chest", LevelRules.onTop(CHEST, DRY));
		assertEquals("chest", LevelRules.onTop(STONE, under), "the ground under it carries it, too");
		assertEquals("oak_log", LevelRules.onTop(LOG, new Around(false, null, null)));
		assertNull(LevelRules.onTop(LOG, DRY));
		assertNull(LevelRules.onTop(AIR, under), "it hangs in the air already");
		assertNull(LevelRules.onTop(WATER, under));
	}

	@Test
	void waterAndLavaAboveTheFloorStay() {
		assertPlan(Work.STAY, "level_ground takes away no water", LevelRules.above(WATER, BY_WATER, false));
		assertPlan(Work.STAY, "level_ground takes away no lava", LevelRules.above(LAVA, DRY, true));
	}

	@Test
	void whatHoldsWaterOrLavaBackStays() {
		assertPlan(Work.STAY, "water is beside it, which would flow out", LevelRules.above(STONE, BY_WATER, false));
		assertPlan(Work.STAY, "lava is beside it, which would flow out", LevelRules.above(STONE, new Around(true, "lava", null), false));
		assertPlan(Work.STAY, "water is beside it, which would flow out", LevelRules.floor(POPPY, BY_WATER));
	}

	@Test
	void whatWouldBeWastedStays() {
		Kind iron = new Kind("iron_ore", null, true, false, true, LevelRules.dropsNothing("stone_pickaxe"));
		String why = "with what you carry, it would break and drop nothing; it takes a stone_pickaxe or a better one";
		assertPlan(Work.STAY, why, LevelRules.above(iron, DRY, false));
		assertPlan(Work.NONE, null, LevelRules.floor(iron, DRY));
		assertEquals("with what you carry, it would break and drop nothing", LevelRules.dropsNothing(null));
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
	void nothingIsDugUnderThePlayerNorDeeperThanAStep() {
		Pos place = new Pos(0, 64, 0);
		assertFalse(LevelRules.mayDigFrom(place, new Pos(0, 63, 0)));
		assertTrue(LevelRules.mayDigFrom(place, new Pos(1, 63, 0)));
		assertFalse(LevelRules.mayDigFrom(place, new Pos(1, 62, 0)));
		assertTrue(LevelRules.mayDigFrom(place, new Pos(0, 66, 0)));
	}

	@Test
	void theHighestLayersComeFirst() {
		assertEquals(64, LevelRules.lowestWith(69));
	}

	@Test
	void aColumnWhoseTopIsOutOfReachIsNotBegunFromBelow() {
		assertFalse(LevelRules.isTooHigh(64, 69));
		assertTrue(LevelRules.isTooHigh(64, 70));
	}

	@Test
	void theHighestBlockComesFirstAndThenTheNearest() {
		Pos high = new Pos(4, 66, 0);
		Pos near = new Pos(1, 65, 0);
		Pos far = new Pos(3, 65, 0);
		Pos low = new Pos(1, 64, 0);
		assertEquals(List.of(high, near, far, low), Stream.of(low, far, near, high).sorted(LevelRules.order(new Pos(0, 64, 0))).toList());
	}

	@Test
	void whatIsOutOfReachTellsWhetherHelperBlocksAreMissing() {
		String way = "no open way leads to a place from which you see and reach it";
		assertEquals(way + ", also not on a pillar of 3 blocks", LevelRules.outOfReach(3));
		assertEquals(way + ", also not on a pillar of 1 block; you carry too few helper blocks, which are blocks such as dirt", LevelRules.outOfReach(1));
		assertEquals(way + "; you carry too few helper blocks, which are blocks such as dirt", LevelRules.outOfReach(0));
	}

	@Test
	void theNextStepFitsTheReason() {
		String leave = "when nobody needs it, take it away with break_block" + AGAIN + "; otherwise leave it there";
		String fluid = "place a block such as dirt into that water or lava with place_block" + AGAIN + ", or leave it there";
		assertHint("call goto to a place beside the area" + AGAIN, LevelRules.above(NOT_KNOWN, DRY, false).why());
		assertHint(leave, LevelRules.above(PLANKS, DRY, false).why());
		assertHint(leave, LevelRules.above(LOG, new Around(false, null, null), false).why());
		assertHint("when nobody needs that, take it away with break_block first" + AGAIN + "; otherwise leave it there", "wall_torch at 1,64,0" + NaturalBlocks.GOES_WITH_IT);
		assertHint("when nobody needs that, take it away with break_block first" + AGAIN + "; otherwise leave it there", "chest stands on it, which somebody may have built");
		assertHint(fluid, LevelRules.above(WATER, DRY, false).why());
		assertHint(fluid, LevelRules.above(STONE, BY_WATER, false).why());
		assertHint(fluid, LevelRules.floor(LAVA, DRY).why());
		assertHint(fluid, BreakRules.refusal(new BreakRules.Block(null, null, false, "water in or beside it", null)));
		assertHint("craft a better pickaxe" + AGAIN + ", or leave it there", LevelRules.dropsNothing("iron_pickaxe"));
		assertHint("craft a better pickaxe" + AGAIN + ", or leave it there", LevelRules.wearsOut());
		assertHint("leave it there to get out over it, or dig stairs into the ground beside the area with break_block" + AGAIN, LevelRules.lastWayOut());
		assertHint("go on with something else; when they are still there some minutes later, call level_ground again with the same arguments", LevelRules.leaves());
		assertHint("place a block next to it with place_block" + AGAIN, LevelRules.touchesNothing());
		assertHint("call make_path to a place beside it" + AGAIN, LevelRules.outOfReach(3));
		assertHint("when it is too high to reach from the ground, get 3 blocks such as dirt or cobblestone, otherwise call make_path to a place beside it" + AGAIN,
			LevelRules.outOfReach(2));
		assertNull(LevelRules.hint(LevelRules.inTheWay()));
		assertEquals("something is in the way of the block for the floor, such as a mob", LevelRules.inTheWay());
	}

	private static void assertHint(String hint, String why) {
		assertEquals(hint, LevelRules.hint(why), why);
	}
}
