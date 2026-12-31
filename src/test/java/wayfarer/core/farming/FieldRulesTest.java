package wayfarer.core.farming;

import org.junit.jupiter.api.Test;
import wayfarer.core.farming.FieldRules.Hoe;
import wayfarer.core.farming.FieldRules.Plan;
import wayfarer.core.farming.FieldRules.Work;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FieldRulesTest {
	private static final Wish HARVEST = Wish.of(null, false);
	private static final Wish NOTHING_AGAIN = Wish.of("none", false);
	private static final Wish CARROTS = Wish.of("carrot", false);
	private static final Wish NETHER_WART = Wish.of("nether_wart", false);
	private static final String TOO_DARK = "it is too dark there for crops, which grow only with a light level of 9 or more";
	private static final String AGAIN = ", then call farm again with the same arguments";

	private static Soil empty(String ground) {
		return new Soil(ground, List.of("dirt", "grass_block", "dirt_path").contains(ground), "air", true, false, true);
	}

	private static Soil below(String ground, String on, boolean ripe) {
		return new Soil(ground, ground.equals("dirt"), on, false, ripe, true);
	}

	private static Plan done(Work work, Crop crop) {
		return new Plan(work, crop, null);
	}

	/** One that carries this much of everything. */
	private static Supplies carrying(int seeds, Hoe hoe, boolean room) {
		return carrying(seeds, false, hoe, room);
	}

	private static Supplies carrying(int seeds, boolean inOffHand, Hoe hoe, boolean room) {
		return new Supplies() {
			@Override
			public int seeds(Crop crop) {
				return seeds;
			}

			@Override
			public boolean hasInOffHand(Crop crop) {
				return inOffHand;
			}

			@Override
			public Hoe hoe() {
				return hoe;
			}

			@Override
			public boolean hasRoom(Crop crop) {
				return room;
			}
		};
	}

	@Test
	void onlyARipeCropIsHarvested() {
		assertEquals(done(Work.HARVEST, Crop.WHEAT), FieldRules.plan(below("farmland", "wheat", true), null, HARVEST));
		assertEquals(done(Work.GROWS, Crop.WHEAT), FieldRules.plan(below("farmland", "wheat", false), null, HARVEST));
		assertEquals(done(Work.GROWS, Crop.WHEAT), FieldRules.plan(below("farmland", "wheat", false), null, CARROTS));
		assertEquals(done(Work.HARVEST, Crop.NETHER_WART), FieldRules.plan(below("soul_sand", "nether_wart", true), null, NOTHING_AGAIN));
	}

	@Test
	void ripeCropsStayWhenTheAiWantsSo() {
		assertEquals(done(Work.RIPE, Crop.WHEAT), FieldRules.plan(below("farmland", "wheat", true), null, Wish.of("carrot", true)));
	}

	@Test
	void whatWasHarvestedIsPlantedAgainAlsoWithAnotherCropNamed() {
		assertEquals(done(Work.PLANT, Crop.WHEAT), FieldRules.plan(empty("farmland"), Crop.WHEAT, HARVEST));
		assertEquals(done(Work.PLANT, Crop.WHEAT), FieldRules.plan(empty("farmland"), Crop.WHEAT, CARROTS));
		assertEquals(done(Work.EMPTY, null), FieldRules.plan(empty("farmland"), Crop.WHEAT, NOTHING_AGAIN));
	}

	@Test
	void farmlandThatHasTurnedBackIsTilledAgain() {
		assertEquals(done(Work.TILL, Crop.WHEAT), FieldRules.plan(empty("dirt"), Crop.WHEAT, HARVEST));
	}

	@Test
	void theGroundIsTilledAndPlantedForTheCropThatIsNamed() {
		assertEquals(done(Work.PLANT, Crop.CARROTS), FieldRules.plan(empty("farmland"), null, CARROTS));
		assertEquals(done(Work.TILL, Crop.CARROTS), FieldRules.plan(empty("dirt"), null, CARROTS));
		assertEquals(done(Work.TILL, Crop.CARROTS), FieldRules.plan(empty("grass_block"), null, CARROTS));
		assertEquals(done(Work.PLANT, Crop.NETHER_WART), FieldRules.plan(empty("soul_sand"), null, NETHER_WART));
	}

	@Test
	void groundForAnotherCropAndPathsAreNoPartOfTheField() {
		for (String ground : List.of("stone", "dirt_path", "soul_sand")) assertEquals(done(Work.NONE, null), FieldRules.plan(empty(ground), null, CARROTS), ground);
		for (String ground : List.of("farmland", "dirt")) assertEquals(done(Work.NONE, null), FieldRules.plan(empty(ground), null, NETHER_WART), ground);
	}

	@Test
	void withoutACropOnlyEmptyFarmlandIsTold() {
		assertEquals(done(Work.EMPTY, null), FieldRules.plan(empty("farmland"), null, HARVEST));
		assertEquals(done(Work.NONE, null), FieldRules.plan(empty("dirt"), null, HARVEST));
		assertEquals(done(Work.NONE, null), FieldRules.plan(below("farmland", "melon_stem", false), null, HARVEST));
	}

	@Test
	void whatStandsOnTheGroundStays() {
		assertEquals(done(Work.TAKEN, null), FieldRules.plan(below("farmland", "melon_stem", false), null, CARROTS));
		assertEquals(done(Work.TAKEN, null), FieldRules.plan(below("dirt", "poppy", false), null, CARROTS));
		assertEquals(done(Work.NONE, null), FieldRules.plan(below("stone", "torch", false), null, CARROTS));
	}

	@Test
	void wildGrassGivesWayOnlyWhereSomethingIsPlanted() {
		List<String> grass = List.of("short_grass", "tall_grass", "fern", "large_fern", "short_dry_grass", "tall_dry_grass", "bush", "dead_bush");
		for (String plant : grass) {
			assertEquals(done(Work.TILL, Crop.CARROTS), FieldRules.plan(below("dirt", plant, false), null, CARROTS), plant);
			assertEquals(done(Work.PLANT, Crop.CARROTS), FieldRules.plan(below("farmland", plant, false), null, CARROTS), plant);
			assertEquals(done(Work.NONE, null), FieldRules.plan(below("farmland", plant, false), null, HARVEST), plant);
			assertEquals(done(Work.NONE, null), FieldRules.plan(below("dirt_path", plant, false), null, CARROTS), plant);
			assertEquals(new Plan(Work.STAYS, null, TOO_DARK), FieldRules.plan(new Soil("dirt", true, plant, false, false, false), null, CARROTS), plant);
		}
	}

	@Test
	void whatSomebodyMayWantToKeepIsNoWildGrass() {
		for (String on : List.of("sunflower", "oak_sapling", "brown_mushroom", "leaf_litter", "firefly_bush", "red_shrub", "sweet_berry_bush", "pumpkin", "snow", "moss_carpet",
			"white_carpet", "torch")) {
			assertEquals(done(Work.TAKEN, null), FieldRules.plan(below("dirt", on, false), null, CARROTS), on);
		}
	}

	@Test
	void inTheDarkNothingIsTilledNorPlantedButNetherWart() {
		assertEquals(new Plan(Work.STAYS, null, TOO_DARK), FieldRules.plan(new Soil("farmland", false, "air", true, false, false), null, CARROTS));
		assertEquals(new Plan(Work.STAYS, null, TOO_DARK), FieldRules.plan(new Soil("dirt", true, "air", true, false, false), null, CARROTS));
		assertEquals(done(Work.PLANT, Crop.NETHER_WART), FieldRules.plan(new Soil("soul_sand", false, "air", true, false, false), null, NETHER_WART));
	}

	@Test
	void whatIsNotLoadedStays() {
		assertEquals(new Plan(Work.STAYS, null, "the game does not know from here what is there"),
			FieldRules.plan(new Soil("void_air", false, "void_air", true, false, false), null, HARVEST));
	}

	@Test
	void aCropIsHarvestedOnlyWithRoomForWhatItDrops() {
		Plan harvest = done(Work.HARVEST, Crop.WHEAT);
		assertNull(FieldRules.lack(harvest, carrying(0, Hoe.NONE, true), 0));
		assertEquals("the inventory has no room for what it drops", FieldRules.lack(harvest, carrying(9, Hoe.GOOD, false), 0));
	}

	@Test
	void plantingTakesOneOfIt() {
		Plan plant = done(Work.PLANT, Crop.WHEAT);
		assertNull(FieldRules.lack(plant, carrying(1, Hoe.NONE, false), 5));
		assertEquals("you carry no more wheat_seeds", FieldRules.lack(plant, carrying(0, Hoe.GOOD, true), 5));
	}

	@Test
	void groundIsTilledOnlyForTheSeedsThatAreLeftAfterThePlacesThatAreReady() {
		Plan till = done(Work.TILL, Crop.CARROTS);
		assertNull(FieldRules.lack(till, carrying(3, Hoe.GOOD, false), 2));
		assertEquals("you carry no more carrot", FieldRules.lack(till, carrying(2, Hoe.GOOD, false), 2));
	}

	@Test
	void tillingTakesAHoeThatIsNotWorthARepairWhenItIsAboutToBreak() {
		Plan till = done(Work.TILL, Crop.CARROTS);
		assertEquals("you carry no hoe to make farmland of it", FieldRules.lack(till, carrying(3, Hoe.NONE, true), 0));
		assertEquals("every hoe that you carry is about to break, and worth a repair", FieldRules.lack(till, carrying(3, Hoe.WEARS_OUT, true), 0));
	}

	@Test
	void seedsInTheOffHandAreNamedWhenThereAreNoOthers() {
		String why = "you carry no more carrot but what is in your off hand, from where farm does not plant";
		assertEquals(why, FieldRules.lack(done(Work.PLANT, Crop.CARROTS), carrying(0, true, Hoe.NONE, true), 0));
		assertNull(FieldRules.lack(done(Work.PLANT, Crop.CARROTS), carrying(1, true, Hoe.NONE, true), 0));
		assertEquals("call equip with item=carrot, off_hand=true and take_off=true" + AGAIN, FieldRules.hint(why));
	}

	@Test
	void whereThereIsNothingToDoNothingIsMissing() {
		assertNull(FieldRules.lack(done(Work.GROWS, Crop.WHEAT), carrying(0, Hoe.NONE, false), 0));
	}

	@Test
	void anAreaWithoutAFieldTellsWhatWasLookedForAndWhereItIs() {
		String look = "call inspect_area to see which blocks are there: y is that of the ground, one below the crops";
		assertEquals("ERR NOT_FARMED | in that area there is no crop at y=64 and no farmland at y=63 | hint=call farm again with y=62, where the ground of the field is",
			FieldRules.noField(63, 62, HARVEST).text());
		assertEquals("ERR NOT_FARMED | in that area there is no crop at y=64 and no farmland at y=63 | hint=" + look
			+ "; to make a field of dirt or grass_block, name in plant what to plant", FieldRules.noField(63, null, HARVEST).text());
		assertEquals("ERR NOT_FARMED | in that area there is no crop at y=64 and no farmland, dirt or grass_block at y=63 | hint=" + look,
			FieldRules.noField(63, null, CARROTS).text());
		assertEquals("ERR NOT_FARMED | in that area there is no crop at y=64 and no soul_sand at y=63 | hint=" + look, FieldRules.noField(63, null, NETHER_WART).text());
	}

	@Test
	void theNextStepFitsTheReason() {
		assertEquals("call goto to a place beside the field" + AGAIN, FieldRules.hint("the game does not know from here what is there"));
		assertEquals("place torches beside it with place_block" + AGAIN, FieldRules.hint(TOO_DARK));
		assertEquals("put things into a chest, or drop some toward a place outside the field" + AGAIN, FieldRules.hint("the inventory has no room for what it drops"));
		assertEquals("craft a hoe" + AGAIN, FieldRules.hint("you carry no hoe to make farmland of it"));
		assertEquals("repair a hoe, or craft another one" + AGAIN, FieldRules.hint("every hoe that you carry is about to break, and worth a repair"));
		assertEquals("get more wheat_seeds" + AGAIN, FieldRules.hint("you carry no more wheat_seeds"));
		assertNull(FieldRules.hint("the server put wheat at 1,64,0 back"));
	}

	@Test
	void whereNoWayLeadsAClosedGateIsNamed() {
		assertEquals("no way leads to it from where you are", FieldRules.noWay(null));
		assertEquals("call goto to one of these places, which opens doors; when it finds no way, follow its hint until you are there" + AGAIN, FieldRules.hint(FieldRules.noWay(null)));
		assertEquals("no way leads to it from where you are, and closed fence gates stay closed, such as the one at 1,64,-2", FieldRules.noWay("1,64,-2"));
		assertEquals("open the fence gate at 1,64,-2 with switch_block, call goto to a place behind it, close it with switch_block" + AGAIN,
			FieldRules.hint(FieldRules.noWay("1,64,-2")));
	}
}
