package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.BuildRules.Asked;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BuildRulesTest {
	@Test
	void forgetStandsAlone() {
		assertNull(BuildRules.arguments(false, false, true));
		assertNull(BuildRules.arguments(true, true, false));
		assertNull(BuildRules.arguments(false, false, false));
		String refused = "ERR INVALID_ARGUMENT | forget=true stands alone | hint=call build with only forget=true to no longer remember the unfinished building,"
			+ " or leave forget out";
		assertEquals(refused, BuildRules.arguments(true, false, true).text());
		assertEquals(refused, BuildRules.arguments(false, true, true).text());
	}

	@Test
	void whatIsNoBlockIsRefused() {
		List<Asked> asked = List.of(new Asked("stone", true, true, null), new Asked("cobble", false, false, null), new Asked("water", true, false, null),
			new Asked("stick", false, false, null));
		assertEquals("ERR INVALID_ARGUMENT | there is no block cobble, stick | hint=write the id of the block, as inspect_area and get_status tell it",
			BuildRules.unknown(asked).text());
	}

	@Test
	void aBlockThatNoItemPlacesIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | no item places water | hint=write open instead of water, in a line after the one with the box around it,"
			+ " and call use with water_bucket when the rest is built", BuildRules.unknown(List.of(new Asked("stone", true, true, null), new Asked("water", true, false, null))).text());
		assertEquals("ERR INVALID_ARGUMENT | no item places nether_portal | hint=write open instead of nether_portal, in a line after the one with the box around it",
			BuildRules.unknown(List.of(new Asked("nether_portal", true, false, null))).text());
	}

	@Test
	void whatIsMadeOfAPlacedBlockIsRefusedWithThatOne() {
		assertEquals("ERR INVALID_ARGUMENT | no item places water_cauldron, only cauldron | hint=write cauldron instead of water_cauldron",
			BuildRules.unknown(List.of(new Asked("cauldron", true, true, null), new Asked("water_cauldron", true, false, "cauldron"))).text());
	}

	@Test
	void anItemThatIsUsedInsteadIsRefusedWithThat() {
		assertEquals("ERR INVALID_ARGUMENT | water_bucket is an item and no block | hint=write open instead of water_bucket, in a line after the one with the box around it,"
			+ " and call use with water_bucket when the rest is built", BuildRules.unknown(List.of(new Asked("water_bucket", false, false, null))).text());
	}

	@Test
	void whatCanBePlacedIsNotRefused() {
		assertNull(BuildRules.unknown(List.of(new Asked("stone", true, true, null), new Asked("wall_torch", true, true, null))));
	}

	@Test
	void whatABlockCannotBeIsRefused() {
		Map<String, List<String>> known = Map.of("facing", List.of("north", "east"), "half", List.of("top", "bottom"));
		assertNull(BuildRules.misnamed(WantedBlock.parse("oak_stairs"), known));
		assertNull(BuildRules.misnamed(WantedBlock.parse("oak_stairs[facing=east,half=top]"), known));
		assertEquals("ERR INVALID_ARGUMENT | oak_stairs has no direction; it has facing, half",
			BuildRules.misnamed(WantedBlock.parse("oak_stairs[facing=east,direction=east]"), known).text());
		assertEquals("ERR INVALID_ARGUMENT | oak_stairs has no half=upper; half can be top, bottom",
			BuildRules.misnamed(WantedBlock.parse("oak_stairs[facing=east,half=upper]"), known).text());
	}

	@Test
	void moreThanTheLimitCannotBeLeft() {
		assertNull(BuildRules.tooMany(BuildRules.MAX_LEFT));
		assertEquals("ERR INVALID_ARGUMENT | there are 4001 blocks still to be placed, and at most 4000 are allowed in one design"
			+ " | hint=design a part of it first, such as one storey, and the next part when that is built", BuildRules.tooMany(4_001).text());
	}

	@Test
	void eachReasonHasANextStep() {
		assertHint("take it away first, a single block with break_block, ground with level_ground, what somebody has built with tear_down, or leave it there with a line"
			+ " that begins with open at=; then call build again", "stone is there, and build does not dig that", BuildRules.taken("stone"));
		assertHint("name a block below it as well, then call build again", "sand would fall from there, because nothing is below it", BuildRules.falls("sand"));
		String road = "call goto to a place beside it, or name stairs that lead up to it as well, then call build again with the same arguments";
		assertHint(road, "no open way leads to a place from which you see and reach it, also not on a pillar of 3 blocks", BuildRules.outOfReach(3, 4, 7, false));
		assertHint(road, "no open way leads to a place from which you see and reach it, also not on a pillar of 3 blocks; beside a hopper, a pillar ends no higher than the hopper,"
			+ " because its blocks would fall into it when you take them away", BuildRules.outOfReach(3, 4, 7, true));
		assertHint("name blocks that connect it to the ground or to the rest of the building as well, then call build again", "nothing is next to it to place it against",
			BuildRules.touchesNothing(true));
		assertHint("leave the side open from which it has to be placed, which is the front of a chest or a furnace and the low side of stairs,"
			+ " or write another facing= for it, or type=single for a chest that is beside another one; then call build again", "you reach it, but only from where it would get to stand in another way, also on a pillar of 3 blocks",
			BuildRules.onlyOtherwise(3, 4, 7));
		assertEquals("something is in the way of stone, such as a mob", BuildRules.inTheWay(null, "stone"));
		assertEquals("Alex at 1,64,0 is in the way of stone", BuildRules.inTheWay("Alex at 1,64,0", "stone"));
		assertNull(BuildRules.hint(BuildRules.inTheWay("Alex at 1,64,0", "stone")));
	}

	@Test
	void whatCannotStandThereHasANextStep() {
		assertHint("name the block that is to hold it as well, such as a wall behind a ladder or a floor below a door, then call build again",
			"nothing holds torch there: it needs a certain block below, above or beside it", BuildRules.notHeld("torch"));
		assertHint("name it as it can stand, or name a block beside, below or above it as well that it can be placed against to stand like that; then call build again",
			"it can only become oak_log[axis=x] or oak_log[axis=y] and not oak_log[axis=z] with the blocks that are there now",
			BuildRules.notLikeThat(WantedBlock.parse("oak_log[axis=z]"), List.of(WantedBlock.parse("oak_log[axis=x]"), WantedBlock.parse("oak_log[axis=y]"))));
	}

	@Test
	void whatOnlyTimeOrAnotherItemMakesOfABlockIsToBeNamedAsItIsPlaced() {
		String hint = "name it as it can stand, then call build again";
		assertHint(hint, "it can only become candle[candles=1] and not candle[candles=3] by being placed",
			BuildRules.notLikeThat(WantedBlock.parse("candle[candles=3]"), List.of(WantedBlock.parse("candle[candles=1]"))));
		assertHint(hint, "it can only become cocoa[age=0,facing=east] and not cocoa[age=2,facing=west] by being placed",
			BuildRules.notLikeThat(WantedBlock.parse("cocoa[age=2,facing=west]"), List.of(WantedBlock.parse("cocoa[age=0,facing=east]"))));
		assertHint("name it as it can stand, or name a block beside, below or above it as well that it can be placed against to stand like that; then call build again",
			"it can only become cocoa[age=0,facing=east] and not cocoa[age=0,facing=west] with the blocks that are there now",
			BuildRules.notLikeThat(WantedBlock.parse("cocoa[age=0,facing=west]"), List.of(WantedBlock.parse("cocoa[age=0,facing=east]"))));
	}

	@Test
	void aBlockThatWakesAGolemHasTwoNextSteps() {
		assertHint("name another block in one of these places, such as pumpkin instead of carved_pumpkin, then call build again; or, to get the golem, call place_block for this"
			+ " last one", "with carved_pumpkin there, these blocks would become a golem, which is a mob", BuildRules.wakes("carved_pumpkin"));
	}

	@Test
	void aBlockThatNoCommandBringsSaysSo() {
		assertHint(null, "the server did not place torch when a command asked for it", BuildRules.notDone("torch"));
	}

	@Test
	void aBlockThatIsGoneAgainSaysSo() {
		assertHint("name a block there that fills its place, or take the water away first: call use with bucket, or name blocks that keep it out; then call build again",
			"torch was placed there and was gone again soon after, because what flows there washes it away", BuildRules.gone("torch", true));
		assertHint(null, "torch was placed there and was gone again soon after", BuildRules.gone("torch", false));
	}

	@Test
	void whatIsBehindAnotherBlockHasANextStep() {
		assertHint("call goto to 3,64,-2, then call build again with the same arguments",
			"a door on the way to it did not open, or something would come off or down with it; it can be placed from 3,64,-2", BuildRules.behindDoor("3,64,-2"));
		assertHint("get what is missing, then call build again with the same arguments",
			"it would close the way to other blocks that are still to be placed, so it comes last", BuildRules.closes());
	}

	@Test
	void whatIsOutOfSightHasANextStep() {
		assertHint("call goto to a place beside it, then call build again with the same arguments",
			"it is too far away for the game to know what is there", BuildRules.outOfSight());
	}

	@Test
	void withTooFewHelperBlocksTheNextStepIsToGetSome() {
		String get = "get as many blocks such as dirt or cobblestone as the highest of these places is above the ground, and 3 more, besides what the building takes, as helper blocks";
		String again = ", then call build again with the same arguments";
		String high = "when it is too high to reach from the ground, " + get + ", otherwise call goto to a place beside it, or name stairs that lead up to it as well" + again;
		String few = "; you carry too few helper blocks, which are blocks such as dirt that the building does not need";
		String noWay = "no open way leads to a place from which you see and reach it";
		assertHint(high, noWay + few, BuildRules.outOfReach(0, 0, 0, false));
		assertHint(high, noWay + few, BuildRules.outOfReach(0, 0, 0, true));
		assertHint(high, noWay + ", also not on a pillar of 1 block" + few, BuildRules.outOfReach(1, 0, 1, false));
		assertHint(high, noWay + ", also not on a pillar of 2 blocks" + few, BuildRules.outOfReach(2, 0, 2, false));
		String three = ", also not on a pillar of 3 blocks";
		assertEquals(noWay + three, BuildRules.outOfReach(3, 0, 3, false));
		// A way up onto the building takes as many as there are layers below, and a rim or a row of them takes some more.
		assertHint(high, noWay + ", also not on a pillar of 8 blocks" + few, BuildRules.outOfReach(8, 8, 8, false));
		assertHint(high, noWay + three + few, BuildRules.outOfReach(3, 40, 42, false));
		assertEquals(noWay + three, BuildRules.outOfReach(3, 40, 43, false));
		assertHint("when it is too high to reach from the ground, " + get + ", otherwise leave the side open from which it has to be placed, which is the front of a chest or a"
				+ " furnace and the low side of stairs, or write another facing= for it, or type=single for a chest that is beside another one; then call build again",
			"you reach it, but only from where it would get to stand in another way" + few, BuildRules.onlyOtherwise(0, 0, 0));
		assertEquals("you reach it, but only from where it would get to stand in another way, also on a pillar of 7 blocks" + few, BuildRules.onlyOtherwise(7, 11, 7));
		assertHint(get + again, "nothing is next to it to place it against" + few, BuildRules.touchesNothing(false));
	}

	@Test
	void whatWouldStandRightAgainstAHelperBlockNeedsEnoughOfThem() {
		WantedBlock lying = WantedBlock.parse("oak_log[axis=x]");
		List<WantedBlock> upright = List.of(WantedBlock.parse("oak_log[axis=y]"));
		String why = "it can only become oak_log[axis=y] and not oak_log[axis=x] with the blocks that are there now";
		assertEquals(why, BuildRules.notLikeThat(lying, upright, 5, 8));
		assertHint("get as many blocks such as dirt or cobblestone as the highest of these places is above the ground, and 3 more, besides what the building takes, as helper blocks,"
				+ " or name a block beside, below or above it as well that it can be placed against to stand like that, then call build again with the same arguments",
			why + "; you carry too few helper blocks, which are blocks such as dirt that the building does not need", BuildRules.notLikeThat(lying, upright, 5, 7));
		assertEquals("it can only become candle[candles=1] and not candle[candles=3] by being placed",
			BuildRules.notLikeThat(WantedBlock.parse("candle[candles=3]"), List.of(WantedBlock.parse("candle[candles=1]")), 5, 0), "no block helps with that");
	}

	@Test
	void aPlaceIsAsHighAsItIsAboveTheHighestOneNearIt() {
		Pos place = new Pos(0, 70, 0);
		assertEquals(6, BuildRules.above(place, List.of(new Pos(1, 64, 0), new Pos(-1, 62, 0)), 4.5));
		assertEquals(6, BuildRules.above(place, List.of(new Pos(1, 64, 0), new Pos(9, 69, 0)), 4.5), "one that is too far away");
		assertEquals(6, BuildRules.above(place, List.of(new Pos(1, 64, 0), new Pos(1, 71, 0)), 4.5), "one above it");
		assertEquals(0, BuildRules.above(place, List.of(), 4.5), "none");
	}

	private static void assertHint(String hint, String text, String why) {
		assertEquals(text, why);
		assertEquals(hint, BuildRules.hint(why));
	}
}
