package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.FillCommands.Command;
import wayfarer.core.building.FillCommands.Put;
import wayfarer.core.nav.Pos;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FillCommandsTest {
	private static final int ALL = 100;

	@Test
	void eachBoxOfTheDesignIsOneCommand() {
		assertCommands(List.of("fill 0 64 -5 2 65 -3 minecraft:stone", "setblock 9 64 0 minecraft:stone", "fill 3 64 -5 3 65 -3 minecraft:dirt"),
			"stone at=0..2,64..65,-5..-3;9,64,0 dirt at=3,64..65,-5..-3", ALL);
	}

	@Test
	void whatALaterLineTakesOutIsInNoCommand() {
		assertCommands(List.of("setblock 0 64 0 minecraft:stone", "fill 3 64 0 4 64 0 minecraft:stone", "setblock 1 64 0 minecraft:glass"),
			"stone at=0..4,64,0 open at=2,64,0 glass at=1,64,0", ALL);
	}

	@Test
	void aPlaceThatIsNamedTwiceComesOnce() {
		assertCommands(List.of("fill 0 64 0 2 64 0 minecraft:stone", "setblock 3 64 0 minecraft:stone"), "stone at=0..2,64,0;1..3,64,0;0..1,64,0", ALL);
	}

	@Test
	void placesThatNeedNothingAreLeftOut() {
		Blueprint design = read("stone at=0..4,64,0");
		List<Command> commands = commands(design).next(place -> place.x() == 2 ? null : put(design, place), ALL);
		assertEquals(List.of("fill 0 64 0 1 64 0 minecraft:stone", "fill 3 64 0 4 64 0 minecraft:stone"), commands.stream().map(Command::text).toList());
		assertEquals(List.of(new Pos(3, 64, 0), new Pos(4, 64, 0)), commands.getLast().places());
	}

	@Test
	void blocksOfOneBoxThatStandInDifferentWaysAreNotOneCommand() {
		Blueprint design = read("torch at=0..2,64,0");
		List<Command> commands = commands(design).next(place -> new Put(place.x() == 1 ? "wall_torch" : "torch", null, null), ALL);
		assertEquals(List.of("setblock 0 64 0 torch", "setblock 2 64 0 torch", "setblock 1 64 0 wall_torch"), commands.stream().map(Command::text).toList());
	}

	@Test
	void secondHalvesComeRightAfterTheFirstOnes() {
		Blueprint design = read("red_bed[facing=east] at=0,64,0..2");
		List<Command> commands = commands(design).next(_ -> new Put("foot", "head", new Pos(1, 0, 0)), ALL);
		assertEquals(List.of("fill 0 64 0 0 64 2 foot", "fill 1 64 0 1 64 2 head"), commands.stream().map(Command::text).toList());
		assertEquals(commands.getFirst().places(), commands.getLast().places());
	}

	@Test
	void noMoreBoxesThanAskedFor() {
		assertCommands(List.of("setblock 0 64 0 minecraft:stone", "setblock 2 64 0 minecraft:stone"), "stone at=0,64,0;2,64,0;4,64,0 dirt at=6,64,0", 2);
		assertCommands(List.of("setblock 0 64 0 minecraft:stone"), "stone at=0,64,0", 1);
	}

	@Test
	void onlyWhatIsChosenComes() {
		Blueprint design = read("stone at=0..4,64,0 dirt at=6,64,0");
		assertCommands(List.of("fill 1 64 0 3 64 0 minecraft:stone"), new FillCommands(design, place -> place.x() % 4 != 0 && place.x() < 5), design, _ -> true, ALL);
	}

	@Test
	void theRestComesNextInTheOrderOfTheDesign() {
		Blueprint design = read("stone at=0,64,0;2,64,0..3;4,64,0;6,64,0 dirt at=8,64,0");
		FillCommands commands = commands(design);
		assertCommands(List.of("setblock 0 64 0 minecraft:stone", "fill 2 64 0 2 64 3 minecraft:stone"), commands, design, _ -> true, 2);
		assertCommands(List.of("setblock 4 64 0 minecraft:stone", "setblock 6 64 0 minecraft:stone"), commands, design, _ -> true, 2);
		assertCommands(List.of("setblock 8 64 0 minecraft:dirt"), commands, design, _ -> true, 2);
		assertCommands(List.of(), commands, design, _ -> true, 2);
	}

	/** The first call finds four boxes in the only one of the design. */
	@Test
	void whatIsThereByNowIsLeftOutOfTheRest() {
		Blueprint design = read("stone at=0..10,64,0");
		FillCommands commands = commands(design);
		assertCommands(List.of("setblock 0 64 0 minecraft:stone"), commands, design, place -> place.x() % 4 != 1, 1);
		assertCommands(List.of("setblock 2 64 0 minecraft:stone", "setblock 4 64 0 minecraft:stone"), commands, design, place -> place.x() != 3, 2);
		assertCommands(List.of("setblock 6 64 0 minecraft:stone", "setblock 8 64 0 minecraft:stone", "setblock 10 64 0 minecraft:stone"), commands, design, place -> place.x() != 7, ALL);
	}

	@Test
	void noPlaceIsAskedAgainForEachCall() {
		Blueprint design = read("stone at=0..99,64,0..9");
		FillCommands commands = commands(design);
		Map<Pos, Integer> asked = new HashMap<>();
		int boxes = 0;
		for (int found = 1; found > 0; boxes += found) {
			found = commands.next(place -> {
				asked.merge(place, 1, Integer::sum);
				return (place.x() + place.z()) % 2 == 0 ? put(design, place) : null;
			}, 10).size();
		}
		assertEquals(500, boxes);
		assertEquals(2, Collections.max(asked.values()));
	}

	@Test
	void aBlockIsTakenAwayWithAir() {
		assertEquals("setblock 1 -2 3 minecraft:air", FillCommands.clear(new Pos(1, -2, 3)));
	}

	private static void assertCommands(List<String> expected, String text, int most) {
		Blueprint design = read(text);
		Function<Pos, Put> puts = place -> put(design, place);
		assertEquals(expected, commands(design).next(puts, most).stream().map(Command::text).toList());
	}

	/** @param open where a block is to come now */
	private static void assertCommands(List<String> expected, FillCommands commands, Blueprint design, Predicate<Pos> open, int most) {
		assertEquals(expected, commands.next(place -> open.test(place) ? put(design, place) : null, most).stream().map(Command::text).toList());
	}

	private static FillCommands commands(Blueprint design) {
		return new FillCommands(design, _ -> true);
	}

	private static Put put(Blueprint design, Pos place) {
		return new Put("minecraft:" + design.blocks().get(place).id(), null, null);
	}

	private static Blueprint read(String text) {
		return Blueprint.read(text).design();
	}
}
