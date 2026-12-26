package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.BuildRules.Asked;

import java.util.List;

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
	void whatIsNotPlacedYetIsNamed() {
		assertNull(BuildRules.notYet(List.of()));
		assertEquals("ERR INVALID_ARGUMENT | build places no block yet that can stand in more than one way, takes two places or holds only on certain blocks: oak_door, torch"
			+ " | hint=write open instead of these ids, in a line after the one with the box around it, and for a door or a bed at both of its places;"
			+ " call place_block for each of them when the rest is built", BuildRules.notYet(List.of("oak_door", "torch")).text());
	}

	@Test
	void moreThanTheLimitCannotBeLeft() {
		assertNull(BuildRules.tooMany(BuildRules.MAX_LEFT));
		assertEquals("ERR INVALID_ARGUMENT | there are 4001 blocks still to be placed, and at most 4000 are allowed in one design"
			+ " | hint=design a part of it first, such as one storey, and the next part when that is built", BuildRules.tooMany(4_001).text());
	}

	@Test
	void eachReasonHasANextStep() {
		assertHint("take it away first with break_block, or leave it there with a line that begins with open at=; then call build again", "stone is there, and build does not dig that", BuildRules.taken("stone"));
		assertHint("name a block below it as well, then call build again", "sand would fall from there, because nothing is below it", BuildRules.falls("sand"));
		String road = "call make_path to a place beside it, then call build again with the same arguments";
		assertHint(road, "no open way leads to a place from which you see and reach it, also not on a pillar of 3 blocks", BuildRules.outOfReach(3));
		assertHint("name blocks that connect it to the ground or to the rest of the building as well, then call build again", "nothing is next to it to place it against",
			BuildRules.touchesNothing(true));
		assertEquals("something is in the way of stone, such as a mob", BuildRules.inTheWay("stone"));
		assertNull(BuildRules.hint(BuildRules.inTheWay("stone")));
	}

	@Test
	void withTooFewHelperBlocksTheNextStepIsToGetSome() {
		String get = "get 4 blocks such as dirt or cobblestone besides what the building takes, as helper blocks";
		String again = ", then call build again with the same arguments";
		String high = "when it is too high to reach from the ground, " + get + ", otherwise call make_path to a place beside it" + again;
		String few = "; you carry too few helper blocks, which are blocks such as dirt that the building does not need";
		String noWay = "no open way leads to a place from which you see and reach it";
		assertHint(high, noWay + few, BuildRules.outOfReach(0));
		assertHint(high, noWay + ", also not on a pillar of 1 block" + few, BuildRules.outOfReach(1));
		assertHint(high, noWay + ", also not on a pillar of 2 blocks" + few, BuildRules.outOfReach(2));
		assertHint(get + again, "nothing is next to it to place it against" + few, BuildRules.touchesNothing(false));
	}

	private static void assertHint(String hint, String text, String why) {
		assertEquals(text, why);
		assertEquals(hint, BuildRules.hint(why));
	}
}
