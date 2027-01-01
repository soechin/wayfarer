package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AreasTest {
	private static final Pos START = new Pos(0, 1, 0);
	private static final Cell FARMLAND = Cell.of("farmland", false, false, 0.9375);

	/** All places in a world that is so wide to each side, and so high. */
	private static List<Pos> all(int side, int high) {
		return IntStream.rangeClosed(-side, side).boxed().flatMap(x -> IntStream.rangeClosed(-side, side).boxed()
			.flatMap(z -> IntStream.rangeClosed(0, high).mapToObj(y -> new Pos(x, y, z)))).toList();
	}

	/** Those that are found from these places. */
	private static Areas areas(Grid grid, Collection<Pos> places) {
		Areas areas = new Areas(grid, (_, _, _) -> {
		});
		places.forEach(areas::find);
		return areas;
	}

	private static List<Pos> places(Areas areas) {
		return areas.between(new Pos(-99, -9, -99), new Pos(99, 99, 99));
	}

	private static Set<Set<Pos>> parted(Areas areas) {
		return places(areas).stream().map(place -> areas.at(place).places()).collect(Collectors.toSet());
	}

	/** How many blocks are looked at when these come to a world. */
	private static int looks(Areas areas, Grid grid, Map<Pos, Cell> come) {
		CountedGrid then = new CountedGrid(grid.with(come));
		areas.change(then.andBack(), come.keySet());
		return then.looks();
	}

	@Test
	void nobodyStandsInTheAirNorInTheGround() {
		Areas areas = areas(TestGrid.flat(-1, 1, 0).andBack(), List.of(START, START.up(5), START.down(1)));
		assertEquals(9, areas.at(START).places().size());
		assertNull(areas.at(START.up(5)));
		assertNull(areas.at(START.down(1)));
		assertEquals(1, parted(areas).size());
	}

	@Test
	void theLastGapInAWallPartsThemAndAnotherOneJoinsThemAgain() {
		TestGrid grid = TestGrid.flat(-3, 3, 0);
		for (int x = -3; x <= 3; x++) if (x != 0) grid.column(x, 1, 1, 2);
		Areas areas = areas(grid.andBack(), List.of(START));
		Areas.Area one = areas.at(START);
		assertSame(one, areas.at(new Pos(0, 1, 3)));
		Pos gap = new Pos(0, 1, 1);
		Grid closed = grid.with(Map.of(gap, Cell.SOLID, gap.up(1), Cell.SOLID));
		areas.change(closed.andBack(), List.of(gap, gap.up(1)));
		assertSame(one, areas.at(START), "the larger side stays what it was");
		assertEquals(28, one.places().size());
		assertNotSame(one, areas.at(new Pos(0, 1, 3)));
		assertEquals(14, areas.at(new Pos(0, 1, 3)).places().size());
		Pos other = new Pos(2, 1, 1);
		areas.change(closed.with(Map.of(other, Cell.OPEN, other.up(1), Cell.OPEN)).andBack(), List.of(other, other.up(1)));
		assertSame(one, areas.at(new Pos(0, 1, 3)));
		assertEquals(43, one.places().size());
	}

	@Test
	void whatIsFarAwayChangesNothing() {
		Areas areas = areas(TestGrid.flat(-3, 3, 0).andBack(), List.of(START));
		areas.change(TestGrid.flat(-3, 3, 0).set(0, 9, 0, Cell.SOLID).andBack(), List.of(new Pos(0, 9, 0)));
		assertEquals(49, areas.at(START).places().size());
		assertEquals(Set.of(new Pos(0, 10, 0)), areas.at(new Pos(0, 10, 0)).places(), "one can stand on it, but nobody gets there");
	}

	@Test
	void theyAreFoundByWhereTheyAre() {
		Areas areas = areas(TestGrid.flat(-20, 20, 0).set(3, 1, 3, Cell.SOLID).andBack(), List.of(START));
		List<Pos> between = areas.between(new Pos(2, 0, 2), new Pos(12, 2, 4));
		assertEquals(33, between.size());
		assertTrue(between.contains(new Pos(3, 2, 3)) && between.contains(new Pos(12, 1, 4)));
		assertEquals(List.of(), areas.between(new Pos(2, 3, 2), new Pos(12, 9, 4)));
		assertEquals(List.of(), areas.between(new Pos(50, 0, 50), new Pos(60, 9, 60)));
	}

	/** From a field one gets up onto the block beside it, and not back down, because that would destroy the crop. So they are two areas. */
	@Test
	void aStepThatDoesNotLeadBackPartsThem() {
		TestGrid grid = TestGrid.flat(0, 1, 0).set(0, 1, 0, Cell.SOLID).set(0, 1, 1, Cell.SOLID).set(1, 0, 0, FARMLAND).set(1, 1, 1, Cell.AVOID);
		Areas areas = areas(grid.andBack(), all(1, 3));
		assertEquals(Set.of(Set.of(new Pos(1, 0, 0)), Set.of(new Pos(0, 2, 0), new Pos(0, 2, 1))), parted(areas));
	}

	/** Whatever is built, and dug, they are the same as when all of them are looked for anew. */
	@Test
	void theyAreWhatALookAtAllOfItFinds() {
		List<Cell> kinds = List.of(Cell.SOLID, Cell.SOLID, Cell.SOLID, Cell.OPEN, Cell.OPEN, Cell.floor(0.5), Cell.stairs(1, 0), FARMLAND, Cell.AVOID, Cell.doorway(0, 1), Cell.WATER);
		int parted = 0;
		int joined = 0;
		for (int seed = 0; seed < 60; seed++) {
			Random random = new Random(seed);
			Map<Pos, Cell> built = new HashMap<>();
			Grid ground = TestGrid.flat(-4, 4, 0);
			Map<Pos, Areas.Area> told = new HashMap<>();
			Areas areas = new Areas(ground.andBack(), (place, from, to) -> {
				assertSame(from, to == null ? told.remove(place) : told.put(place, to));
			});
			all(4, 8).forEach(areas::find);
			for (int turn = 0; turn < 60; turn++) {
				Set<Pos> changed = new HashSet<>();
				for (int more = random.nextInt(3); more >= 0; more--) {
					Pos at = new Pos(random.nextInt(9) - 4, random.nextInt(6), random.nextInt(9) - 4);
					built.put(at, kinds.get(random.nextInt(kinds.size())));
					changed.add(at);
				}
				int before = parted(areas).size();
				Grid grid = ground.with(built).remembered().andBack();
				areas.change(grid, changed);
				Areas anew = areas(grid, all(4, 8));
				assertEquals(parted(anew), parted(areas), "seed " + seed + ", turn " + turn);
				assertEquals(new HashSet<>(places(anew)), new HashSet<>(places(areas)));
				assertEquals(told, places(areas).stream().collect(Collectors.toMap(place -> place, areas::at)), "who is told of each move knows where each place is");
				if (parted(areas).size() > before) parted++;
				if (parted(areas).size() < before) joined++;
			}
		}
		assertTrue(parted > 200 && joined > 200, parted + " and " + joined);
	}

	/** Without fields and doorways every step leads back, so that they are all that the player gets to. */
	@Test
	void theyAreWhereThePlayerGetsTo() {
		List<Cell> kinds = List.of(Cell.SOLID, Cell.SOLID, Cell.OPEN, Cell.floor(0.5), Cell.floor(0.0625), Cell.stairs(0, 1), Cell.trapdoor(0.1875, 1, 0), Cell.AVOID, Cell.WATER);
		for (int seed = 0; seed < 300; seed++) {
			Random random = new Random(seed);
			TestGrid grid = TestGrid.flat(-3, 3, 0);
			for (int i = 0; i < 60; i++) grid.set(random.nextInt(7) - 3, random.nextInt(4), random.nextInt(7) - 3, kinds.get(random.nextInt(kinds.size())));
			for (Set<Pos> area : parted(areas(grid.andBack(), all(3, 6)))) {
				for (Pos from : area) assertEquals(Region.around(grid.andBack(), from, Integer.MAX_VALUE).ticks().keySet(), area, "seed " + seed);
			}
		}
	}

	/** A floor of rooms, each 4 by 4 with walls 3 high, and a way through the middle of each wall. */
	private static TestGrid rooms(int side) {
		TestGrid grid = TestGrid.flat(-side, side, 0);
		for (int x = -side; x <= side; x++) {
			for (int z = -side; z <= side; z++) {
				if ((Math.floorMod(x, 5) == 0 || Math.floorMod(z, 5) == 0) && Math.floorMod(x, 5) != 2 && Math.floorMod(z, 5) != 2) grid.column(x, 1, z, 3);
			}
		}
		return grid;
	}

	@Test
	void aBlockTakesNoLongerInALargeBuildingThanInASmallOne() {
		List<Integer> looks = new ArrayList<>();
		// In the smaller one, the way around the closed gap is still far from the edge of the world.
		for (int side : List.of(20, 60)) {
			TestGrid grid = rooms(side);
			Areas areas = areas(grid.andBack(), List.of(new Pos(1, 1, 1)));
			assertTrue(areas.at(new Pos(1, 1, 1)).places().size() > side * side);
			looks.add(looks(areas, grid, Map.of(new Pos(3, 1, 3), Cell.SOLID)));
			looks.add(looks(areas, grid, Map.of(new Pos(2, 1, 0), Cell.SOLID, new Pos(2, 2, 0), Cell.SOLID)));
		}
		assertEquals(looks.subList(0, 2), looks.subList(2, 4));
	}

	/** The two ends of a way that is closed in two places at once were linked only by what is between these. */
	@Test
	void whatHungTogetherOnlyThroughAPartThatIsCutOffIsPartedToo() {
		TestGrid grid = TestGrid.flat(-30, 30, 0);
		for (int x = -30; x <= 30; x++) {
			for (int z : List.of(-1, 1)) grid.column(x, 1, z, 5);
		}
		Areas areas = areas(grid.andBack(), List.of(START));
		Map<Pos, Cell> walls = Map.of(new Pos(-5, 1, 0), Cell.SOLID, new Pos(-5, 2, 0), Cell.SOLID, new Pos(5, 1, 0), Cell.SOLID, new Pos(5, 2, 0), Cell.SOLID);
		areas.change(grid.with(walls).andBack(), walls.keySet());
		// One place on top of each of the two, the middle, and the ends.
		assertEquals(Set.of(1, 9, 25), parted(areas).stream().map(Set::size).collect(Collectors.toSet()));
		assertNotSame(areas.at(new Pos(-6, 1, 0)), areas.at(new Pos(6, 1, 0)));
	}

	/** Of a wall with a gap at its far end, both sides belong together. A block on top of it changes nothing about that, so nobody has to go all the way to the gap. */
	@Test
	void aBlockOnTopOfAWallTakesNoLongerWhereTheWayAroundItIsLong() {
		List<Integer> looks = new ArrayList<>();
		for (int side : List.of(10, 40)) {
			TestGrid grid = TestGrid.flat(-side, side, 0);
			for (int z = -side; z < side; z++) grid.column(0, 1, z, 3);
			Areas areas = areas(grid.andBack(), List.of(new Pos(-1, 1, 0), new Pos(0, 4, 0)));
			assertSame(areas.at(new Pos(-1, 1, 0)), areas.at(new Pos(1, 1, 0)));
			looks.add(looks(areas, grid, Map.of(new Pos(0, 4, 0), Cell.SOLID)));
			assertSame(areas.at(new Pos(-1, 1, 0)), areas.at(new Pos(1, 1, 0)));
		}
		assertEquals(looks.get(0), looks.get(1));
	}

	@Test
	void toPartARoomFromTheRestTakesNoLongerInALargeBuilding() {
		List<Integer> looks = new ArrayList<>();
		for (int side : List.of(10, 40)) {
			TestGrid grid = rooms(side);
			for (Pos gap : List.of(new Pos(0, 1, 2), new Pos(2, 1, 5), new Pos(5, 1, 2))) grid.column(gap.x(), gap.y(), gap.z(), 2);
			Areas areas = areas(grid.andBack(), List.of(new Pos(1, 1, 1)));
			looks.add(looks(areas, grid, Map.of(new Pos(2, 1, 0), Cell.SOLID, new Pos(2, 2, 0), Cell.SOLID)));
			Areas.Area room = areas.at(new Pos(1, 1, 1));
			assertEquals(16, room.places().size());
			assertNotNull(areas.at(new Pos(1, 1, -1)));
			assertFalse(room.places().contains(new Pos(1, 1, -1)));
		}
		assertEquals(looks.get(0), looks.get(1));
	}
}
