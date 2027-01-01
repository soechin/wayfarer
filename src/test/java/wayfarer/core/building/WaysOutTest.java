package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.going.Door;
import wayfarer.core.going.RouteSearch;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.CountedGrid;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.nav.TestGrid;
import wayfarer.core.observe.Box;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaysOutTest {
	private static final int SIDE = 5;
	private static final Pos GAP = new Pos(0, 1, 0);
	private static final Pos SOUTH = new Pos(0, 1, 3);
	private static final Cell FARMLAND = Cell.of("farmland", false, false, 0.9375);
	private static final Box WALL = new Box(-SIDE, 1, 0, SIDE, 3, 0);

	/** A floor with a wall across it that has one gap, two blocks high. */
	private static TestGrid wallWithAGap() {
		return wallWithAGap(SIDE);
	}

	/** @param side how far it goes to each side of the gap */
	private static TestGrid wallWithAGap(int side) {
		TestGrid grid = TestGrid.flat(-side, side, 0);
		for (int x = -side; x <= side; x++) grid.column(x, x == 0 ? 3 : 1, 0, x == 0 ? 1 : 3);
		return grid;
	}

	private static Region region(Grid grid, Pos from) {
		return Region.around(grid.andBack(), from, PathFinder.MAX_VISITED);
	}

	private static boolean parts(Grid grid, Pos block) {
		return parts(grid, Map.of(block, Cell.SOLID));
	}

	private static boolean parts(Grid grid, Map<Pos, Cell> blocks) {
		return WaysOut.parts(grid, blocks, region(grid, SOUTH)::has);
	}

	@Test
	void aBlockInTheOnlyGapPartsTheTwoSides() {
		assertTrue(parts(wallWithAGap(), GAP), "at the feet");
		assertTrue(parts(wallWithAGap(), GAP.up(1)), "at the head");
	}

	@Test
	void aBlockThatOneCanWalkAroundPartsNothing() {
		assertFalse(parts(TestGrid.flat(-SIDE, SIDE, 0), GAP));
		assertFalse(parts(wallWithAGap().set(3, 1, 0, Cell.OPEN).set(3, 2, 0, Cell.OPEN), GAP), "there is another gap");
	}

	@Test
	void theWayAroundCanBeAsLongAsALargeBuildingIsWide() {
		int far = 40;
		assertTrue(parts(wallWithAGap(far), GAP), "there is no other gap");
		assertFalse(parts(wallWithAGap(far).set(far, 1, 0, Cell.OPEN).set(far, 2, 0, Cell.OPEN), GAP), "there is one at its end");
	}

	@Test
	void aBlockPartsNothingThatWasNotOneBefore() {
		TestGrid closed = wallWithAGap().set(0, 2, 0, Cell.SOLID);
		assertFalse(parts(closed, GAP), "only one side was reached");
		assertFalse(parts(wallWithAGap(), new Pos(4, 4, 0)), "nobody gets near it");
	}

	/** A floor with a rock on its west side that is two blocks high, and one block as a step up to it. */
	private static TestGrid rockWithAStep() {
		TestGrid grid = TestGrid.flat(-SIDE, SIDE, 0);
		for (int x = -SIDE; x < 0; x++) {
			for (int z = -SIDE; z <= SIDE; z++) grid.column(x, 1, z, 2);
		}
		return grid.set(0, 1, 0, Cell.SOLID);
	}

	/** The same rock with two slabs to jump up over, the lower one at the foot of the higher one. Whoever jumps there has the head three blocks above the lower one. */
	private static TestGrid rockWithSlabs() {
		Cell slab = Cell.of("oak_slab", false, false, 0.5);
		return rockWithAStep().set(0, 2, 0, slab).set(1, 1, 0, slab);
	}

	@Test
	void aBlockOverTheHeadOfWhoeverJumpsFromASlabPartsAboveFromBelow() {
		Pos lower = new Pos(1, 1, 0);
		assertTrue(parts(rockWithSlabs(), lower.up(3)));
		assertFalse(parts(rockWithSlabs(), lower.up(4)), "above the head");
		Grid after = rockWithSlabs().with(Map.of(lower.up(3), Cell.SOLID));
		Pos top = new Pos(-SIDE, 3, 0);
		assertEquals(Set.of(lower, new Pos(1, 1, -1), new Pos(1, 1, 1), new Pos(2, 1, 0)),
			Set.copyOf(WaysOut.cutOff(after, lower.up(3), region(rockWithSlabs(), top)::has, region(after, top))), "the ground, for one on the rock");
	}

	private static boolean partsWithout(Grid grid, Pos block) {
		return WaysOut.parts(grid, Map.of(block, Cell.OPEN), region(grid, SOUTH)::has);
	}

	@Test
	void aStepThatIsDugPartsWhatIsAboveItFromWhatIsBelow() {
		assertTrue(partsWithout(rockWithAStep(), GAP));
		assertFalse(partsWithout(rockWithAStep().set(0, 1, 2, Cell.SOLID), GAP), "there is another step");
		assertFalse(partsWithout(rockWithAStep(), new Pos(-SIDE, 2, 0)), "a hollow in the rock is no more than a step deep");
		assertFalse(partsWithout(TestGrid.flat(-SIDE, SIDE, 0).set(0, 1, 0, Cell.SOLID), GAP), "a single block leads nowhere");
	}

	/** A field in a corner of the ground, moved to the east by so much, and beside it a block from which nobody jumps down onto it, because that would destroy the crop. */
	private static Grid field(int east) {
		TestGrid grid = TestGrid.flat(0, 1 + east, 0);
		for (int x = 0; x <= 1 + east; x++) {
			for (int z = 0; z <= 1 + east; z++) {
				if (x < east || z > 1) grid.set(x, 0, z, Cell.AVOID);
			}
		}
		return grid.set(east, 1, 0, Cell.SOLID).set(east, 1, 1, Cell.SOLID).set(1 + east, 0, 0, FARMLAND);
	}

	@Test
	void whereAStepDoesNotLeadBackItIsTheSameWhereverTheFieldIs() {
		for (int east = 0; east < 8; east++) {
			Grid field = field(east);
			Predicate<Pos> reached = region(field, new Pos(east, 2, 0))::has;
			assertTrue(reached.test(new Pos(1 + east, 0, 0)), "over the ground beside it");
			assertTrue(WaysOut.parts(field, Map.of(new Pos(1 + east, 2, 1), Cell.SOLID), reached), "a block over that ground");
			assertTrue(WaysOut.parts(field, Map.of(new Pos(1 + east, 1, 1), Cell.AVOID), reached), "a fence on it");
			// From then on one gets out of the field, and not back.
			Grid fenced = field.with(Map.of(new Pos(1 + east, 1, 1), Cell.AVOID));
			reached = region(fenced, new Pos(1 + east, 0, 0))::has;
			assertTrue(reached.test(new Pos(east, 2, 0)));
			assertFalse(WaysOut.parts(fenced, Map.of(new Pos(east, 4, 0), Cell.SOLID), reached), "above the heads");
			assertTrue(WaysOut.parts(fenced, Map.of(new Pos(1 + east, 3, 0), Cell.SOLID), reached), "over whoever jumps out of the field");
		}
	}

	/** Between the ground and a platform there is a wall with two steps in it, which are not part of what counts, and the higher one is over a block that is still to come. */
	@Test
	void whatDoesNotCountIsAWayAllTheSame() {
		TestGrid grid = TestGrid.flat(-SIDE, SIDE, 0);
		for (int x = -SIDE; x <= SIDE; x++) {
			grid.column(x, 1, 0, x == 0 ? 1 : x == 1 ? 2 : 4);
			for (int z = -SIDE; z < 0; z++) grid.column(x, 1, z, x == 1 ? 2 : 4);
		}
		Pos block = new Pos(1, 3, 0);
		Region region = region(grid, SOUTH);
		assertTrue(region.has(new Pos(1, 3, -1)));
		Predicate<Pos> counts = place -> region.has(place) && place.z() != 0;
		assertTrue(WaysOut.parts(grid, Map.of(block, Cell.SOLID), counts), "the platform from the ground");
		assertFalse(WaysOut.parts(grid, Map.of(block, Cell.SOLID), counts.and(place -> place.z() > 0)), "the ground alone is still one");
		// On top of the wall beside it, where the player gets only over a pillar.
		Pos top = new Pos(2, 5, 0);
		assertFalse(WaysOut.parts(grid, Map.of(block.up(1), Cell.SOLID), place -> place.equals(top) || counts.test(place) && place.z() > 0), "nor was it ever one with that");
	}

	/**
	 * A closed door that the player opens, a place to the west of its doorway, where the closed leaf is, and the ground in front of it, from which they also get to
	 * that place past the {@link #GAP}.
	 *
	 * @param open where the leaf is once the door is open
	 */
	private static Grid besideADoor(Cell open) {
		TestGrid grid = TestGrid.flat(-SIDE, SIDE, 0);
		Pos doorway = GAP.offset(1, 0, -1);
		for (int x = -1; x <= 2; x++) grid.column(x, 1, -2, 3);
		grid.column(-1, 1, -1, 3).column(-1, 1, 0, 3).column(2, 1, -1, 3).door(doorway.x(), doorway.y(), doorway.z(), -1, 0);
		Door door = new Door(doorway, "oak_door", Cell.doorway(-1, 0), open, true, Set.of(), null);
		return new RouteSearch().doors(grid, half -> half.sameColumn(doorway) ? door : null);
	}

	/** From the ground nobody gets through the doorway to the west when the open leaf is in the way there, although whoever stands in it gets there. */
	@Test
	void aDoorwayIsAWayOnlyForWhoComesFromTheRightSide() {
		assertTrue(parts(besideADoor(Cell.doorway(0, 1)), Map.of(GAP, Cell.SOLID, GAP.up(1), Cell.SOLID)), "the open leaf is toward the ground");
		assertFalse(parts(besideADoor(Cell.doorway(0, -1)), Map.of(GAP, Cell.SOLID, GAP.up(1), Cell.SOLID)), "it is on the other side");
	}

	/** So it takes no longer in a large room than in a small one. */
	@Test
	void whereThePlayerGetsToLessThanTwoOfThemNothingIsLookedFor() {
		TestGrid wall = wallWithAGap();
		Grid near = (x, y, z) -> {
			assertTrue(Math.abs(x - GAP.x()) <= 1 && Math.abs(z - GAP.z()) <= 1, "no look at " + x + "," + z);
			return wall.cell(x, y, z);
		};
		Map<Pos, Cell> block = Map.of(GAP, Cell.SOLID);
		assertFalse(WaysOut.parts(near, block, _ -> false));
		assertFalse(WaysOut.parts(near, block, GAP.offset(0, 0, 1)::equals));
	}

	/** The room is a single place, and the field around it goes so far to each side. */
	@Test
	void toPartASmallRoomTakesNoLongerBesideALargeField() {
		Set<Integer> looks = new HashSet<>();
		for (int side : List.of(10, 40)) {
			TestGrid grid = TestGrid.flat(-side, side, 0);
			for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (x != 0 || z > 0) grid.column(x, 1, z, 3);
			CountedGrid counted = new CountedGrid(grid);
			assertTrue(WaysOut.parts(counted, Map.of(new Pos(0, 1, -1), Cell.SOLID, new Pos(0, 2, -1), Cell.SOLID), _ -> true));
			looks.add(counted.looks());
		}
		assertEquals(1, looks.size(), looks.toString());
	}

	/** In random worlds, from and to all of the places that the player gets to. */
	@Test
	void itIsWhatALookFromEachPlaceTells() {
		List<Cell> kinds = List.of(Cell.SOLID, Cell.SOLID, Cell.SOLID, Cell.of("oak_slab", false, false, 0.5), FARMLAND, Cell.AVOID, Cell.OPEN);
		int parted = 0;
		Random random = new Random(5);
		for (int world = 0; world < 400; world++) {
			TestGrid grid = TestGrid.flat(-2, 2, 0);
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) grid.set(x, random.nextInt(3), z, kinds.get(random.nextInt(kinds.size())));
			}
			Set<Pos> reached = region(grid, GAP).ticks().keySet();
			for (int i = 0; i < 10; i++) {
				Map<Pos, Cell> come = Map.of(new Pos(random.nextInt(5) - 2, random.nextInt(5), random.nextInt(5) - 2), kinds.get(random.nextInt(kinds.size())));
				Grid after = grid.with(come);
				boolean parts = reached.stream().filter(after::standable).anyMatch(from -> {
					Region then = region(after, from);
					return region(grid, from).ticks().keySet().stream().anyMatch(to -> after.standable(to) && !then.has(to));
				});
				assertEquals(parts, WaysOut.parts(grid, come, reached::contains), "world " + world + ", " + come);
				if (parts) parted++;
			}
		}
		assertTrue(parted > 100, "only " + parted);
	}

	@Test
	void whoTakesABridgeAwayCutsOffWhatIsBehindIt() {
		TestGrid bridge = TestGrid.flat(-SIDE, SIDE, 0);
		for (int x = -1; x <= 1; x++) {
			for (int z = -SIDE; z <= SIDE; z++) if (z != 0) bridge.set(x, 0, z, Cell.OPEN);
		}
		Pos west = new Pos(-1, 0, 0);
		Region now = region(bridge, new Pos(0, 1, 0));
		Grid after = bridge.with(Map.of(west, Cell.OPEN));
		assertEquals(List.of(new Pos(-2, 1, 0)), WaysOut.cutOff(after, west, now::has, region(after, new Pos(0, 1, 0))), "the land in the west");
		assertEquals(List.of(new Pos(0, 1, 0)), WaysOut.cutOff(after, west, now::has, region(after, new Pos(-2, 1, 0))), "the rest of the bridge");
		assertEquals(List.of(), WaysOut.cutOff(after, west, _ -> false, region(after, new Pos(-2, 1, 0))), "where the player did not get before");
	}

	/** A bridge 5 blocks above the ground with stairs down at both ends, and so many blocks to each side of its middle. */
	private static TestGrid bridgeWithStairs(int half) {
		TestGrid grid = TestGrid.flat(-half - 2, half + 2, 0);
		for (int x = -half; x <= half; x++) grid.set(x, 5, 0, Cell.SOLID);
		for (int step = 0; step < 5; step++) grid.column(-half - 1, 1, step, 5 - step).column(half + 1, 1, step, 5 - step);
		return grid;
	}

	private static boolean cutsOff(Grid grid, Pos from, int x) {
		Pos block = new Pos(x, 5, 0);
		Grid after = Stretch.around(grid.with(Map.of(block, Cell.OPEN)), block).andBack();
		return WaysOut.cutsOff(Stretch.around(grid, block).andBack(), after, from, block,
			place -> place.y() == 6 && place.z() == 0 && place.x() != x && grid.standable(new Pos(place.x(), 1, 0)));
	}

	@Test
	void aLongWayRoundIsNoneToTheRestOfABridge() {
		int half = Stretch.FAR + 4;
		Pos middle = new Pos(0, 6, 0);
		assertTrue(cutsOff(bridgeWithStairs(half), middle, 1), "down at one end and up at the other");
		assertTrue(region(bridgeWithStairs(half).set(1, 5, 0, Cell.OPEN), middle).has(new Pos(2, 6, 0)), "although they do get there");
		assertFalse(cutsOff(bridgeWithStairs(half), new Pos(half - 1, 6, 0), half), "behind its last block there is nothing more of it");
		assertFalse(cutsOff(bridgeWithStairs(5), middle, 1), "the way round is short");
		assertFalse(cutsOff(bridgeWithStairs(half), new Pos(0, 1, 2), 1), "from the ground they did not get up there on a short way before");
	}

	@Test
	void ofABlockInTwoPlacesBothAreInTheWay() {
		TestGrid wide = wallWithAGap().set(1, 1, 0, Cell.OPEN).set(1, 2, 0, Cell.OPEN);
		assertFalse(parts(wide, GAP), "one goes around the one");
		assertTrue(parts(wide, Map.of(GAP, Cell.AVOID, GAP.offset(1, 0, 0), Cell.AVOID)), "a bed takes both");
	}

	@Test
	void theWorldHasTheBlockInItsPlaceAlone() {
		Grid grid = TestGrid.flat(-1, 1, 0).with(Map.of(GAP, Cell.SOLID));
		assertEquals(Cell.SOLID, grid.cell(GAP));
		for (Pos other : new Pos[] {GAP.offset(1, 0, 0), GAP.up(1), GAP.offset(0, 0, 1)}) assertEquals(Cell.OPEN, grid.cell(other));
	}

	@Test
	void whoeverGetsNoFartherThanTheBuildingIsClosedIn() {
		TestGrid room = TestGrid.flat(-SIDE, SIDE, 0);
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				if (Math.abs(x) == 2 || Math.abs(z) == 2) room.column(x, 1, z, 3);
			}
		}
		Region inside = region(room, GAP);
		assertEquals(9, inside.ticks().size());
		assertTrue(WaysOut.isClosedIn(inside, 9, new Box(-2, 1, -2, 2, 3, 2)), "although they could not get farther before");
		assertTrue(WaysOut.isClosedIn(inside, 9, new Box(-1, 1, -1, 1, 1, 1)), "right up to the edge of the building");
		for (Box part : new Box[] {new Box(0, 1, -1, 1, 1, 1), new Box(-1, 1, -1, 0, 1, 1), new Box(-1, 1, 0, 1, 1, 1), new Box(-1, 1, -1, 1, 1, 0)}) {
			assertFalse(WaysOut.isClosedIn(inside, 9, part), "one gets out of " + part.text());
		}
	}

	@Test
	void whoeverIsInTheSmallerPartIsClosedIn() {
		Region south = region(wallWithAGap().set(0, 1, 0, Cell.SOLID), SOUTH);
		assertEquals(55, south.ticks().size());
		assertTrue(WaysOut.isClosedIn(south, 111, WALL));
		assertFalse(WaysOut.isClosedIn(south, 110, WALL), "the other part is no larger");
	}

	@Test
	void whoeverDoesNotStandIsNot() {
		Region none = region(TestGrid.flat(-SIDE, SIDE, 0), GAP.up(5));
		assertTrue(none.whole() && none.ticks().isEmpty());
		assertFalse(WaysOut.isClosedIn(none, 0, WALL));
		assertFalse(WaysOut.isClosedIn(none, 100, WALL));
	}

	@Test
	void whoeverGetsFartherThanTheSearchIsNot() {
		assertFalse(WaysOut.isClosedIn(Region.around(TestGrid.flat(-SIDE, SIDE, 0), GAP, 5), 1_000, new Box(-9, 1, -9, 9, 1, 9)));
	}
}
