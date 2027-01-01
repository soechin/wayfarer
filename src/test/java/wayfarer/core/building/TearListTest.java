package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TearListTest {
	private static final Pos ORIGIN = new Pos(0, 64, 0);

	private static TearList list(String text) {
		TearList.Reading reading = TearList.read(text);
		assertNull(reading.refusal());
		return reading.list();
	}

	@Test
	void linesForTheSamePlaceAddUp() {
		TearList house = list("cobblestone at=0..8,64..69,0..8\nglass at=0..8,64..69,0..8");
		assertTrue(house.names(ORIGIN, "cobblestone", "cobblestone"));
		assertTrue(house.names(ORIGIN, "glass", "glass"));
		assertFalse(house.names(ORIGIN, "chest", "chest"), "another kind");
		assertFalse(house.names(new Pos(0, 63, 0), "glass", "glass"), "another place");
		assertEquals(List.of("cobblestone", "glass"), house.ids());
		assertEquals(new Box(0, 64, 0, 8, 69, 8), house.box());
	}

	/** A house of 20 by 20 by 10, which has more places than that when each of its 9 kinds counts them again. */
	@Test
	void oneBoxAroundAWholeHouseForEachOfItsKindsIsNotTooLarge() {
		String house = " at=0..19,64..73,0..19\n";
		assertEquals(4_000, list(String.join(house, "cobblestone", "oak_planks", "oak_stairs", "glass", "oak_door", "torch", "ladder", "white_bed", "chest") + house).places().size());
	}

	@Test
	void moreDifferentPlacesThanCanBeLookedAtAreRefused() {
		String full = "at=0..31,64..95,0..31";
		assertNull(TearList.read("stone " + full + " glass " + full).refusal());
		assertEquals("ERR INVALID_ARGUMENT | there are 32769 places in all lines together, with each box counted once, and at most 32768 are allowed | hint=make a part of it"
			+ " with each call, such as one storey", TearList.read("stone " + full + " glass " + full + ";0,64,32").refusal().text());
	}

	@Test
	void aBlockIsNamedByItsItemAsWellAndHoweverItStands() {
		TearList torches = list("- torch[facing=east] n=2 at=0..1,64,0");
		assertTrue(torches.names(ORIGIN, "wall_torch", "torch"));
		assertFalse(list("wall_torch at=0,64,0").names(ORIGIN, "torch", "torch"), "one on the floor");
	}

	@Test
	void openTakesPlacesOutOfTheLinesBefore() {
		TearList list = list("stone at=0..2,64,0 open at=0,64,0 glass at=2,64,0");
		assertEquals(Set.of(new Pos(1, 64, 0), new Pos(2, 64, 0)), list.places());
		assertEquals(List.of("stone", "glass"), list.ids());
	}

	@Test
	void whatIsLeftOpenIsToldApartFromWhatIsOnlyNotNamed() {
		TearList list = list("oak_door at=0,64..65,0;5,64..65,0 open at=0,65,0;5,64,0");
		assertTrue(list.leavesOpen(ORIGIN.up(1)));
		assertTrue(list.leavesOpen(new Pos(5, 64, 0)));
		assertFalse(list.leavesOpen(ORIGIN));
		assertFalse(list("oak_door at=0,64,0").leavesOpen(ORIGIN.up(1)));
	}

	@Test
	void aLaterLineForOneHalfTakesTheOtherOneAsWell() {
		assertFalse(list("stone at=0,64..70,0 open at=0,64..65,0 oak_door at=0,64,0").leavesOpen(ORIGIN.up(1)));
		assertFalse(list("stone at=0,64..70,0 open at=0,64..65,0 oak_door[half=upper] at=0,65,0").leavesOpen(ORIGIN));
		assertTrue(list("stone at=0,64..70,0 open at=0,64..65,0 stone at=0,64,0").leavesOpen(ORIGIN.up(1)), "a block with only one place");
	}

	@Test
	void aListThatCannotBeReadOrNamesNothingIsRefused() {
		assertEquals("no block is named", TearList.read("").refusal().reason());
		assertEquals("ERR INVALID_ARGUMENT | no block is left, because later lines leave all of its places open | hint=write the lines with open only for places in which every"
			+ " block is to stay", TearList.read("stone at=0,64,0 open at=0..4,64,0").refusal().text());
	}

	@Test
	void theTwoHalvesOfADoorOrABedBelongTogether() {
		Map<String, String> upper = Map.of("half", "upper");
		Map<String, String> foot = Map.of("part", "foot", "facing", "east");
		assertTrue(TearList.isSecondHalf("oak_door", upper));
		assertFalse(TearList.isSecondHalf("red_bed", foot));
		assertEquals(ORIGIN, TearList.otherHalf(ORIGIN.up(1), "oak_door", upper));
		assertEquals(ORIGIN.up(1), TearList.otherHalf(ORIGIN, "oak_door", Map.of("half", "lower")));
		assertEquals(new Pos(1, 64, 0), TearList.otherHalf(ORIGIN, "red_bed", foot));
		assertNull(TearList.otherHalf(ORIGIN, "stone", Map.of()));
	}
}
