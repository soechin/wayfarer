package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What a world remembers for many searches is the same as what one that looks anew each time finds. */
class StepsTest {
	/** Every kind of block that a move depends on, and room more often than the rest. */
	private static final List<Cell> KINDS = List.of(Cell.OPEN, Cell.OPEN, Cell.OPEN, Cell.OPEN, Cell.OPEN, Cell.OPEN, Cell.SOLID, Cell.SOLID, Cell.SOLID, Cell.floor(0.5),
		Cell.stairs(1, 0), Cell.WATER, Cell.HARMFUL, Cell.doorway(0, 1));
	private static final int WIDE = 7;
	private static final int HIGH = 14;

	/** A world of random blocks, for a player who falls that far and has blocks for walls that are so much too high. */
	private record Random3D(Map<Pos, Cell> cells, int mostDrop, int mostLift) implements Grid {
		@Override
		public Cell cell(int x, int y, int z) {
			return cells.getOrDefault(new Pos(x, y, z), Cell.OPEN);
		}

		@Override
		public double lift(Pos foot, int blocks) {
			return 20.0 * blocks;
		}
	}

	private static Map<Pos, Cell> blocks(Random random) {
		Map<Pos, Cell> cells = new HashMap<>();
		for (int x = 0; x < WIDE; x++) for (int y = 0; y < HIGH; y++) for (int z = 0; z < WIDE; z++) cells.put(new Pos(x, y, z), kind(random));
		return cells;
	}

	private static Cell kind(Random random) {
		return KINDS.get(random.nextInt(KINDS.size()));
	}

	@Test
	void aroundOtherBlocksTheyAreFoundAnewAndElsewhereTheyAreKnown() {
		Random random = new Random(5);
		for (int round = 0; round < 60; round++) {
			Map<Pos, Cell> before = blocks(random);
			Map<Pos, Cell> changed = new HashMap<>();
			Pos at = new Pos(random.nextInt(WIDE), random.nextInt(HIGH), random.nextInt(WIDE));
			for (int i = 0; i <= random.nextInt(3); i++) changed.put(at.up(i), kind(random));
			if (random.nextBoolean()) changed.put(new Pos(random.nextInt(WIDE), random.nextInt(HIGH), random.nextInt(WIDE)), kind(random));
			Map<Pos, Cell> after = new HashMap<>(before);
			after.putAll(changed);
			int mostDrop = random.nextBoolean() ? Body.MAX_DROP : 6;
			int mostLift = random.nextInt(3);
			Grid world = new Random3D(before, mostDrop, mostLift).remembered();
			before.keySet().forEach(world::steps);
			Grid patched = world.with(changed);
			Grid anew = new Random3D(after, mostDrop, mostLift);
			for (Pos place : before.keySet()) {
				assertEquals(anew.cell(place), patched.cell(place));
				assertEquals(anew.steps(place), patched.steps(place), () -> "from " + place + " with " + changed);
				assertEquals(anew.andBack().steps(place), patched.andBack().steps(place), () -> "back from " + place + " with " + changed);
			}
		}
	}

	@Test
	void betweenOtherBlocksThatAreFarApartTheyAreKnown() {
		Grid world = TestGrid.flat(-9, 9, 0).remembered();
		Grid patched = world.with(Map.of(new Pos(-5, 1, -5), Cell.SOLID, new Pos(5, 1, 5), Cell.SOLID));
		for (Pos place : List.of(new Pos(0, 1, 0), new Pos(-5, 1, 5), new Pos(-3, 1, -5), new Pos(3, 1, 5))) {
			assertSame(world.steps(place), patched.steps(place));
			assertSame(world.andBack().steps(place), patched.andBack().steps(place));
		}
		assertFalse(patched.steps(new Pos(4, 1, 5)).leadTo(new Pos(5, 1, 5)));
		assertFalse(patched.andBack().steps(new Pos(-4, 1, -5)).leadTo(new Pos(-5, 1, -5)));
	}

	/** On top of a wall, how bad it is to slip depends on what is at its foot, as far down as anybody survives a fall. */
	@Test
	void whatIsFarBelowMattersForWhoeverCanSlipDownThere() {
		for (int high : List.of(Body.MAX_DROP + 3, Body.MAX_DROP + 19)) {
			Pos top = new Pos(0, high + 1, 0);
			Grid wall = TestGrid.flat(-2, 2, 0).column(0, 1, 0, high).remembered();
			assertEquals(2, wall.andBack().steps(top).danger());
			Map<Pos, Cell> lava = Map.of(new Pos(1, 0, 0), Cell.HARMFUL);
			assertEquals(10, wall.with(lava).steps(top).danger());
			assertEquals(10, wall.with(lava).andBack().steps(top).danger());
		}
	}

	@Test
	void whereTheWorldEndsNobodyGoesOnAndElsewhereAllIsTheSame() {
		Random random = new Random(7);
		Pos low = new Pos(1, 0, 2);
		Pos high = new Pos(5, 0, 5);
		for (int round = 0; round < 30; round++) {
			Map<Pos, Cell> cells = blocks(random);
			Grid world = new Random3D(cells, Body.MAX_DROP, 0);
			Grid within = world.remembered().within(low, high);
			Grid anew = world.with((x, y, z) -> x < low.x() || x > high.x() || z < low.z() || z > high.z() ? Cell.AVOID : world.cell(x, y, z));
			for (Pos place : cells.keySet()) {
				assertEquals(anew.cell(place), within.cell(place));
				assertEquals(anew.steps(place), within.steps(place), () -> "from " + place);
				assertEquals(anew.andBack().steps(place), within.andBack().steps(place), () -> "back from " + place);
			}
		}
	}

	@Test
	void aWorldThatRemembersLooksAtEachBlockOnce() {
		Map<Pos, Integer> looked = new HashMap<>();
		Grid world = (x, y, z) -> {
			looked.merge(new Pos(x, y, z), 1, Integer::sum);
			return y < 0 ? Cell.SOLID : Cell.OPEN;
		};
		Grid remembered = world.remembered();
		Region.around(remembered, new Pos(-20, 0, 15), 500);
		Region.around(remembered.andBack(), new Pos(-20, 0, 15), 500);
		assertEquals(1, looked.values().stream().mapToInt(times -> times).max().orElseThrow());
		assertSame(remembered.andBack(), remembered.andBack());
	}

	/** It is changed 20 times, and every time somebody has looked at some of it. */
	@Test
	void aWorldThatIsRememberedWhileItChangesIsWhatItIsNow() {
		Random random = new Random(11);
		Pos low = new Pos(-99, 0, -99);
		Pos high = new Pos(99, 0, 99);
		for (int round = 0; round < 20; round++) {
			Map<Pos, Cell> cells = blocks(random);
			int mostDrop = random.nextBoolean() ? Body.MAX_DROP : 6;
			int mostLift = random.nextInt(3);
			Remembered known = new Random3D(Map.copyOf(cells), mostDrop, mostLift).remembered();
			for (int time = 0; time < 20; time++) {
				Remembered before = known;
				List<Pos> seen = cells.keySet().stream().filter(_ -> random.nextInt(4) > 0).toList();
				Map<Pos, Steps> then = new HashMap<>();
				Map<Pos, Steps> thenBack = new HashMap<>();
				seen.forEach(place -> then.put(place, before.steps(place)));
				if (random.nextInt(4) > 0) seen.forEach(place -> thenBack.put(place, before.andBack().steps(place)));
				Map<Pos, Cell> changed = new HashMap<>();
				for (int more = random.nextInt(4); more > 0; more--) changed.put(new Pos(random.nextInt(WIDE), random.nextInt(HIGH), random.nextInt(WIDE)), kind(random));
				cells.putAll(changed);
				Grid anew = new Random3D(Map.copyOf(cells), mostDrop, mostLift);
				known = before.then(anew, changed.keySet(), low, high);
				for (Pos place : cells.keySet()) {
					assertEquals(anew.cell(place), known.cell(place));
					assertEquals(anew.steps(place), known.steps(place), () -> "from " + place + " with " + changed);
					assertEquals(anew.andBack().steps(place), known.andBack().steps(place), () -> "back from " + place + " with " + changed);
				}
				then.forEach((place, steps) -> assertEquals(steps, before.steps(place), "who still has the one before finds in it what they have seen"));
				thenBack.forEach((place, steps) -> assertEquals(steps, before.andBack().steps(place)));
			}
		}
	}

	@Test
	void whatIsRememberedIsLookedAtAgainOnlyWhereSomethingHasChanged() {
		Pos start = new Pos(0, 1, 0);
		Pos block = new Pos(5, 1, 5);
		List<Integer> looks = new ArrayList<>();
		for (int side : List.of(10, 30)) {
			TestGrid world = TestGrid.flat(-side, side, 0);
			Remembered known = world.remembered();
			Region.around(known.andBack(), start, Integer.MAX_VALUE);
			CountedGrid then = new CountedGrid(world.with(Map.of(block, Cell.SOLID)));
			Region around = Region.around(known.then(then, List.of(block), new Pos(-32, 0, -32), new Pos(31, 0, 31)).andBack(), start, Integer.MAX_VALUE);
			assertTrue(around.has(block.up(1)) && !around.has(block));
			looks.add(then.looks());
		}
		assertEquals(looks.get(0), looks.get(1), "no more of them in a larger world");
		assertTrue(looks.get(0) < 20, "only at the block and above it: " + looks.get(0));
	}

	@Test
	void whatIsFartherAwayIsLookedAtAnewWithoutAWord() {
		TestGrid world = TestGrid.flat(-20, 20, 0);
		Remembered known = world.remembered();
		Region.around(known.andBack(), new Pos(0, 1, 0), Integer.MAX_VALUE);
		List<Pos> blocks = List.of(new Pos(-17, 1, 0), new Pos(17, 1, 0), new Pos(0, 1, -17), new Pos(0, 1, 17));
		Remembered then = known.then(world.with(blocks.stream().collect(Collectors.toMap(block -> block, _ -> Cell.SOLID))), List.of(), new Pos(-16, 0, -16), new Pos(15, 0, 15));
		blocks.forEach(block -> assertEquals(Cell.SOLID, then.cell(block)));
		blocks.forEach(block -> assertTrue(then.andBack().standable(block.up(1))));
		blocks.forEach(block -> assertEquals(Cell.OPEN, known.cell(block)));
	}

	@Test
	void oneMoreCanLeadFartherThanToANeighbor() {
		Pos from = new Pos(1, 1, 1);
		Pos far = new Pos(1, 4, 0);
		Steps steps = TestGrid.flat(0, 2, 0).steps(from);
		Steps more = steps.and(from, far, 30);
		assertFalse(steps.leadTo(far));
		assertTrue(more.leadTo(far));
		assertEquals(new Moves.Move(far, 3, 30, true), more.moves().getLast());
		assertEquals(steps.moves(), more.moves().subList(0, steps.moves().size()));
	}

	@Test
	void alongSeveralPlacesTheTicksAddUp() {
		Grid world = TestGrid.flat(0, 2, 0);
		List<Pos> straight = List.of(new Pos(0, 1, 1), new Pos(1, 1, 1), new Pos(2, 1, 1));
		assertEquals(2 * Steps.along(world, straight.subList(0, 2)), Steps.along(world, straight), 1e-9);
		assertTrue(Steps.along(world, straight) > 0);
		assertEquals(Double.POSITIVE_INFINITY, Steps.along(world, List.of(straight.getFirst(), straight.getLast())));
	}

	@Test
	void withoutAnyOtherBlocksItIsTheSameWorld() {
		Grid world = TestGrid.flat(0, 1, 0);
		assertSame(world, world.with(Map.of()));
	}
}
