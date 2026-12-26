package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.BuildRules.Asked;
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
		List<Asked> asked = List.of(new Asked("stone", true, true), new Asked("cobble", false, false), new Asked("water", true, false), new Asked("stick", false, false));
		assertEquals("ERR INVALID_ARGUMENT | there is no block cobble, stick | hint=write the id of the block, as inspect_area and get_status tell it",
			BuildRules.unknown(asked).text());
	}

	@Test
	void aBlockThatNoItemPlacesIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | no item places water | hint=write open instead of water, in a line after the one with the box around it,"
			+ " and call use with water_bucket when the rest is built",
			BuildRules.unknown(List.of(new Asked("stone", true, true), new Asked("water", true, false))).text());
		assertEquals("ERR INVALID_ARGUMENT | no item places nether_portal | hint=write open instead of nether_portal, in a line after the one with the box around it", BuildRules.unknown(List.of(new Asked("nether_portal", true, false))).text());
	}

	@Test
	void anItemThatIsUsedInsteadIsRefusedWithThat() {
		assertEquals("ERR INVALID_ARGUMENT | water_bucket is an item and no block | hint=write open instead of water_bucket, in a line after the one with the box around it,"
			+ " and call use with water_bucket when the rest is built", BuildRules.unknown(List.of(new Asked("water_bucket", false, false))).text());
	}

	@Test
	void whatCanBePlacedIsNotRefused() {
		assertNull(BuildRules.unknown(List.of(new Asked("stone", true, true), new Asked("wall_torch", true, true))));
	}

	@Test
	void whatHasNoDirectionIsNamed() {
		assertNull(BuildRules.undirected(List.of()));
		assertEquals("ERR INVALID_ARGUMENT | the design does not say which way these are to stand: oak_stairs[facing=], oak_sign[rotation=] | hint=write that in brackets behind"
			+ " each id, such as oak_stairs[facing=east]. facing= is north, east, south or west: for stairs the way up, for a door the way one looks who walks in from outside,"
			+ " for a bed the way from its foot to its head, for a chest or a furnace the side on which its front is. In a line of inspect_area without facing= it is north."
			+ " rotation= is for a sign the side from which one reads it: 0 south, 4 west, 8 north, 12 east",
			BuildRules.undirected(List.of("oak_stairs[facing=]", "oak_sign[rotation=]")).text());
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
		String road = "call make_path to a place beside it, or name stairs that lead up to it as well, then call build again with the same arguments";
		assertHint(road, "no open way leads to a place from which you see and reach it, also not on a pillar of 3 blocks", BuildRules.outOfReach(false, 3));
		assertHint("name blocks that connect it to the ground or to the rest of the building as well, then call build again", "nothing is next to it to place it against",
			BuildRules.touchesNothing(true));
		assertHint(road, "no open way leads to a place from which you see and reach it so that it gets to stand like that, also not on a pillar of 3 blocks",
			BuildRules.outOfReach(true, 3));
		assertEquals("something is in the way of stone, such as a mob", BuildRules.inTheWay("stone"));
		assertNull(BuildRules.hint(BuildRules.inTheWay("stone")));
	}

	@Test
	void whatCannotStandThereHasANextStep() {
		assertHint("name the block that is to hold it as well, such as a wall behind a ladder or a floor below a door, then call build again",
			"nothing holds torch there: it needs a certain block below, above or beside it", BuildRules.notHeld("torch"));
		assertHint("name it as it can stand, or name a block beside, below or above it as well that it can be placed against to stand like that; then call build again",
			"it can only become oak_log[axis=x] or oak_log[axis=y] and not oak_log[axis=z] with the blocks that are there now",
			BuildRules.notLikeThat("oak_log[axis=z]", List.of("oak_log[axis=x]", "oak_log[axis=y]")));
	}

	@Test
	void whatIsBehindAnotherBlockHasANextStep() {
		assertHint("call goto to a place behind the door, such as inside the house, then call build again with the same arguments",
			"a door is on the way to it, and build goes around doors, open or not", BuildRules.behindDoor());
		assertHint("get what is missing, then call build again with the same arguments",
			"it would close the way to other blocks that are still to be placed, so it comes last", BuildRules.closes());
	}

	@Test
	void withTooFewHelperBlocksTheNextStepIsToGetSome() {
		String get = "get 4 blocks such as dirt or cobblestone besides what the building takes, as helper blocks";
		String again = ", then call build again with the same arguments";
		String high = "when it is too high to reach from the ground, " + get + ", otherwise call make_path to a place beside it, or name stairs that lead up to it as well" + again;
		String few = "; you carry too few helper blocks, which are blocks such as dirt that the building does not need";
		String noWay = "no open way leads to a place from which you see and reach it";
		assertHint(high, noWay + few, BuildRules.outOfReach(false, 0));
		assertHint(high, noWay + ", also not on a pillar of 1 block" + few, BuildRules.outOfReach(false, 1));
		assertHint(high, noWay + ", also not on a pillar of 2 blocks" + few, BuildRules.outOfReach(false, 2));
		assertHint(get + again, "nothing is next to it to place it against" + few, BuildRules.touchesNothing(false));
	}

	private static void assertHint(String hint, String text, String why) {
		assertEquals(text, why);
		assertEquals(hint, BuildRules.hint(why));
	}
}
