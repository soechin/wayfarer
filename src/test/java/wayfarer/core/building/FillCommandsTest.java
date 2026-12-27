package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.FillCommands.Command;
import wayfarer.core.building.FillCommands.Put;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.function.Function;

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
		List<Command> commands = FillCommands.next(design, place -> place.x() == 2 ? null : put(design, place), ALL);
		assertEquals(List.of("fill 0 64 0 1 64 0 minecraft:stone", "fill 3 64 0 4 64 0 minecraft:stone"), commands.stream().map(Command::text).toList());
		assertEquals(List.of(new Pos(3, 64, 0), new Pos(4, 64, 0)), commands.getLast().places());
	}

	@Test
	void blocksOfOneBoxThatStandInDifferentWaysAreNotOneCommand() {
		Blueprint design = read("torch at=0..2,64,0");
		List<Command> commands = FillCommands.next(design, place -> new Put(place.x() == 1 ? "wall_torch" : "torch", null, null), ALL);
		assertEquals(List.of("setblock 0 64 0 torch", "setblock 2 64 0 torch", "setblock 1 64 0 wall_torch"), commands.stream().map(Command::text).toList());
	}

	@Test
	void secondHalvesComeRightAfterTheFirstOnes() {
		Blueprint design = read("red_bed[facing=east] at=0,64,0..2");
		List<Command> commands = FillCommands.next(design, _ -> new Put("foot", "head", new Pos(1, 0, 0)), ALL);
		assertEquals(List.of("fill 0 64 0 0 64 2 foot", "fill 1 64 0 1 64 2 head"), commands.stream().map(Command::text).toList());
		assertEquals(commands.getFirst().places(), commands.getLast().places());
	}

	@Test
	void noMoreBoxesThanAskedFor() {
		assertCommands(List.of("setblock 0 64 0 minecraft:stone", "setblock 2 64 0 minecraft:stone"), "stone at=0,64,0;2,64,0;4,64,0 dirt at=6,64,0", 2);
		assertCommands(List.of("setblock 0 64 0 minecraft:stone"), "stone at=0,64,0", 1);
	}

	@Test
	void aBlockIsTakenAwayWithAir() {
		assertEquals("setblock 1 -2 3 minecraft:air", FillCommands.clear(new Pos(1, -2, 3)));
	}

	private static void assertCommands(List<String> expected, String text, int most) {
		Blueprint design = read(text);
		Function<Pos, Put> puts = place -> put(design, place);
		assertEquals(expected, FillCommands.next(design, puts, most).stream().map(Command::text).toList());
	}

	private static Put put(Blueprint design, Pos place) {
		return new Put("minecraft:" + design.blocks().get(place).id(), null, null);
	}

	private static Blueprint read(String text) {
		return Blueprint.read(text).design();
	}
}
