package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlueprintTest {
	@Test
	void theBlocksComeLayerByLayerFromTheBottomUp() {
		assertBlocks("stone 0,64,1; stone 1,64,1; dirt 0,64,2; dirt 5,65,0; stone 0,65,1; stone 1,65,1", "dirt at=5,65,0;0,64,2 stone at=0..1,64..65,1");
	}

	@Test
	void whereTwoEntriesNameTheSamePlaceTheLaterOneCounts() {
		assertBlocks("stone 0,64,0; glass 1,64,0; stone 2,64,0", "stone at=0..2,64,0 glass at=1,64,0");
		assertBlocks("stone 0,64,0; stone 1,64,0; stone 2,64,0", "glass at=1,64,0 stone at=0..2,64,0");
	}

	@Test
	void openTakesPlacesOutOfTheEntriesBeforeIt() {
		assertBlocks("stone 0,64,0; torch 2,64,0; stone 3,64,0", "stone at=0..3,64,0 open at=1..2,64,0;9,9,9 torch at=2,64,0");
	}

	@Test
	void itsBoxHasAllThatIsPlaced() {
		assertEquals(new Box(-3, 60, -9, 5, 70, 2), read("stone at=5,64,2;-3,70,0;0,60,-9 dirt at=99,99,99 open at=99,99,99").box());
	}

	@Test
	void aBoxCanHaveTheSecondHalvesInItAsWell() {
		Blueprint design = read("stone at=0..2,64,0 oak_door at=1,65,0 red_bed[facing=west] at=0,64,3");
		assertEquals(new Box(0, 64, 0, 2, 65, 3), design.box());
		assertEquals(new Box(-1, 64, 0, 2, 66, 3), design.boxWithHalves());
	}

	@Test
	void itsLinesCanBeReadAgain() {
		Blueprint design = read("- minecraft:stone n=9 at=2..0,64,0; open at=1,64,0\noak_stairs[facing=east, half=top] at=1,65,0");
		assertEquals(List.of("stone at=0..2,64,0", "open at=1,64,0", "oak_stairs[facing=east,half=top] at=1,65,0"), design.lines());
		assertEquals(design, read(String.join("\n", design.lines())));
	}

	@Test
	void twoAreEqualWhenTheSameBlocksGoToTheSamePlaces() {
		Blueprint design = read("stone at=0..2,64,0 open at=1,64,0");
		Blueprint same = read("stone at=2,64,0;0,64,0");
		assertEquals(design, same);
		assertEquals(design.hashCode(), same.hashCode());
		assertNotEquals(design, read("stone at=0..2,64,0"));
		assertNotEquals(design, read("dirt at=2,64,0;0,64,0"));
		assertNotEquals((Object) same, "stone at=2,64,0;0,64,0");
	}

	@Test
	void aDoorMakesRoomForItsUpperHalf() {
		assertBlocks("stone 0,63,0; oak_door 0,64,0; stone 0,66,0", "stone at=0,63..66,0 oak_door at=0,64,0");
	}

	@Test
	void aBedMakesRoomForItsHead() {
		String floor = "stone at=-1..1,64,0;0,64,-1;0,64,1 ";
		assertBlocks("stone 0,64,-1; stone -1,64,0; red_bed[facing=south] 0,64,0; stone 1,64,0", floor + "red_bed[facing=south] at=0,64,0");
		assertBlocks("stone 0,64,-1; stone -1,64,0; red_bed[facing=east] 0,64,0; stone 0,64,1", floor + "red_bed[facing=east] at=0,64,0");
		// It can lie any way, so all of its neighbors stay.
		assertBlocks("stone 0,64,-1; stone -1,64,0; red_bed 0,64,0; stone 1,64,0; stone 0,64,1", floor + "red_bed at=0,64,0");
	}

	@Test
	void bothPlacesInOneRangeAreOneDoorOrBed() {
		assertBlocks("oak_door 0,64,0; oak_door 1,64,0; stone 0,66,0", "stone at=0,66,0 oak_door at=0..1,64..65,0");
		assertBlocks("oak_door 0,64,0; oak_door 0,66,0", "oak_door at=0,64..67,0");
		assertBlocks("red_bed[facing=east] 0,64,0", "red_bed[facing=east] at=0..1,64,0");
		// Its foot is at the higher number, and nothing beside the two places changes.
		assertBlocks("stone 0,64,0; red_bed[facing=west] 2,64,0; stone 3,64,0", "stone at=0..3,64,0 red_bed[facing=west] at=1..2,64,0");
	}

	@Test
	void theSecondHalfIsLeftOutWhenTheFirstOneIsNamed() {
		assertBlocks("oak_door[facing=east] 0,64,0", "oak_door[facing=east] at=0,64,0 oak_door[facing=east,half=upper] at=0,65,0");
		assertBlocks("red_bed[facing=south] 0,64,0", "red_bed[facing=south,part=head] at=0,64,1 red_bed[facing=south] at=0,64,0");
		// As inspect_area tells one that faces north.
		assertBlocks("red_bed 0,64,0", "red_bed[part=head] at=0,64,-1 red_bed at=0,64,0");
	}

	@Test
	void theSecondHalfAloneIsRefused() {
		String lower = "name only the lower half: the upper one comes with it";
		assertRefused("oak_door[half=upper] at=0,65,0 is the upper half of a door, and its lower half is not named", lower, "stone at=0,64,0 oak_door[half=upper] at=0,65,0");
		assertRefused("oak_door[half=upper] at=0,65,0 is the upper half of a door, and its lower half is not named", lower,
			"birch_door at=0,64,0 oak_door[half=upper] at=0,65,0");
		String foot = "name only the foot: the head comes with it, on the side to which facing= points";
		assertRefused("red_bed[part=head,facing=east] at=0,64,0 is the head of a bed, and its foot is not named", foot,
			"red_bed at=1,64,0 red_bed[part=head,facing=east] at=0,64,0");
		assertRefused("red_bed[part=head] at=0,64,0 is the head of a bed, and its foot is not named", foot, "red_bed[part=head] at=0,64,0");
	}

	@Test
	void aSecondHalfThatIsTakenOutAgainDoesNoHarm() {
		assertBlocks("stone 0,65,0", "oak_door[half=upper] at=0,65,0 stone at=0,65,0");
	}

	@Test
	void whatHasTheSamePropertiesWithoutTwoPlacesIsNoDoor() {
		assertBlocks("oak_trapdoor[half=upper] 0,64,0; oak_trapdoor[half=upper] 0,65,0", "oak_trapdoor[half=upper] at=0,64..65,0");
	}

	@Test
	void theSecondPlaceOfADoorOrABedIsTaken() {
		Blueprint design = read("oak_door at=0,64,0 red_bed[facing=east] at=5,64,0 stone at=9,64,0");
		assertEquals(List.of(new Pos(0, 64, 0), new Pos(0, 65, 0)), design.places(new Pos(0, 64, 0)));
		assertEquals(List.of(new Pos(5, 64, 0), new Pos(6, 64, 0)), design.places(new Pos(5, 64, 0)));
		assertEquals(List.of(new Pos(9, 64, 0)), design.places(new Pos(9, 64, 0)));
		for (Pos taken : List.of(new Pos(0, 64, 0), new Pos(0, 65, 0), new Pos(6, 64, 0), new Pos(9, 64, 0))) assertTrue(design.takes(taken), taken.toString());
		assertFalse(design.takes(new Pos(9, 65, 0)));
	}

	@Test
	void whatIsNamedLaterForTheSecondPlaceIsRefused() {
		String hint = "name each place for one block only: a door also takes the place above the one that you name, and a bed the next one on the side to which facing= points";
		assertRefused("oak_door[facing=east] at=0,64,0 also takes 0,65,0, and glass at=0,65,0 takes that place, too", hint, "oak_door[facing=east] at=0,64,0 glass at=0,65,0");
		assertRefused("red_bed[facing=west] at=2,64,0 also takes 1,64,0, and red_bed[facing=east] at=0,64,0 takes that place, too", hint,
			"red_bed[facing=east] at=0,64,0 red_bed[facing=west] at=2,64,0");
	}

	@Test
	void aDoorOrABedOfWhichOnlyOneHalfIsLeftOpenIsRefused() {
		assertRefused("oak_door[facing=east] at=0,64,0 also takes 0,65,0, and a later line leaves that place open",
			"to place it, write the line with open before its own; to leave it out, write open at=0,64,0;0,65,0", "oak_door[facing=east] at=0,64,0 open at=0,65,0");
		assertRefused("red_bed[facing=west] at=2,64,0 also takes 1,64,0, and a later line leaves that place open",
			"to place it, write the line with open before its own; to leave it out, write open at=2,64,0;1,64,0", "red_bed[facing=west] at=2,64,0 open at=0..1,64,0");
		assertRefused("oak_door at=0,64,0 also takes 0,65,0, and a later line leaves that place open",
			"to place it, write the line with open before its own; to leave it out, write open at=0,64,0;0,65,0", "oak_door at=0,64..65,0 open at=0,65,0");
	}

	@Test
	void aDoorMayComeIntoADoorwayThatWasLeftOpenBefore() {
		assertBlocks("oak_door 0,64,0; stone 0,66,0", "stone at=0,64..66,0 open at=0,64..65,0 oak_door at=0,64,0");
		assertBlocks("stone 0,66,0", "stone at=0,66,0 oak_door at=0,64,0 open at=0,64..65,0");
	}

	@Test
	void aDesignThatPlacesNothingIsRefused() {
		String hint = "write the lines with open before those of what goes into these places";
		assertRefused("no block is left, because later lines leave all of its places open", hint, "stone at=0..3,64,0 open at=0..5,60..70,0");
		assertRefused("no block is left, because later lines leave all of its places open", hint, "open at=0,64,0");
	}

	@Test
	void whatCannotBeReadIsRefused() {
		assertRefused("stone has no at= behind it", "write where it goes, such as stone at=10..18,64,-5", "stone");
	}

	@Test
	void aRefusalSaysWhichLineItIsAbout() {
		assertEquals(2, Blueprint.read("stone at=1,2,3\ndirt").line());
		assertEquals(0, Blueprint.read("\noak_door at=0,64,0 glass at=0,65,0").line(), "it is about two entries");
		assertEquals(0, Blueprint.read("\nstone at=1,2,3").line());
	}

	@Test
	void aDesignCanBeMoved() {
		Blueprint moved = read("stone at=0..2,0,0;5,1,-1 open at=1,0,0 oak_door[facing=east] at=0,1,0").moved(100, 64, -200);
		assertEquals(List.of("stone at=100..102,64,-200;105,65,-201", "open at=101,64,-200", "oak_door[facing=east] at=100,65,-200"), moved.lines());
		assertEquals(read(String.join("\n", moved.lines())), moved);
		assertEquals(new Box(100, 64, -201, 105, 66, -200), moved.boxWithHalves(), "with the upper half of the door");
		assertTrue(moved.takes(new Pos(100, 66, -200)));
	}

	@Test
	void aDesignIsNotMovedFartherThanItCouldBeReadAgain() {
		Blueprint design = read("stone at=0..1,0,0 open at=5,0,0");
		assertEquals(new Box(99_999_994, 0, 0, 99_999_995, 0, 0), design.moved(99_999_994, 0, 0).box());
		assertNull(design.moved(99_999_995, 0, 0), "what stays open would be too far away");
	}

	private static Blueprint read(String text) {
		Blueprint.Reading reading = Blueprint.read(text);
		assertNull(reading.refusal());
		return reading.design();
	}

	private static void assertBlocks(String expected, String text) {
		assertEquals(expected, read(text).blocks().entrySet().stream().map(block -> {
			Pos place = block.getKey();
			return block.getValue().describe(block.getValue().id(), block.getValue().state()) + " " + place.x() + "," + place.y() + "," + place.z();
		}).collect(Collectors.joining("; ")));
	}

	private static void assertRefused(String reason, String hint, String text) {
		Blueprint.Reading reading = Blueprint.read(text);
		assertEquals("ERR INVALID_ARGUMENT | " + reason + " | hint=" + hint, reading.refusal().text());
		assertNull(reading.design());
	}
}
