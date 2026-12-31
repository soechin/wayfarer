package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathFinderTest {
	private static final Pos START = new Pos(0, 1, 0);
	/** From the start four blocks to the east, one block to the north of the straight way. */
	private static final List<Pos> AROUND = List.of(new Pos(0, 1, -1), new Pos(1, 1, -1), new Pos(2, 1, -1), new Pos(3, 1, -1),
		new Pos(4, 1, -1), new Pos(4, 1, 0));

	@Test
	void walksStraightOnFlatGround() {
		var r = PathFinder.find(TestGrid.flat(-5, 5, 0), START, new Goal(3, 1, 0));
		assertEquals(List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0)), r.steps());
	}

	/** Derived: one of the two blocks that lead on toward the target is always at most half the diagonal of a block beside the line. */
	@Test
	void ofRoutesThatTakeEquallyLongItGoesForTheOneNearestToTheStraightLine() {
		TestGrid g = TestGrid.flat(-30, 30, 0);
		for (int[] to : new int[][] {{9, 9}, {10, 5}, {7, 3}, {20, 9}, {1, 12}}) {
			for (int[] side : new int[][] {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
				assertNearTheLine(g, to[0] * side[0], to[1] * side[1]);
				assertNearTheLine(g, to[1] * side[0], to[0] * side[1]);
			}
		}
	}

	private static void assertNearTheLine(Grid g, int x, int z) {
		int shortest = Math.abs(x) + Math.abs(z);
		// On open ground it tries no more places than the route has, or it would not be found.
		var r = PathFinder.search(g, START, new Goal(x, 1, z), shortest + 1);
		assertTrue(r.found(), "to " + x + ", " + z);
		assertEquals(shortest, r.steps().size());
		for (Pos p : r.steps()) {
			assertTrue(Math.abs(p.x() * z - p.z() * x) / Math.hypot(x, z) <= Math.sqrt(0.5) + 1e-9, "beside the line to " + x + ", " + z + ": " + p);
		}
	}

	@Test
	void standingOnTheGoalIsAnEmptyRoute() {
		var r = PathFinder.find(TestGrid.flat(-5, 5, 0), START, Goal.at(START));
		assertTrue(r.found());
		assertEquals(List.of(), r.steps());
	}

	@Test
	void ofSeveralFloorsItGoesToTheOneAtTheHeightOfTheGoal() {
		TestGrid stairs = TestGrid.flat(-5, 5, 0).set(1, 1, 1, Cell.SOLID).set(1, 2, 0, Cell.SOLID).set(0, 3, 0, Cell.SOLID);
		assertEquals(List.of(new Pos(0, 1, 1), new Pos(1, 2, 1), new Pos(1, 3, 0), new Pos(0, 4, 0)),
			PathFinder.find(stairs, START, new Goal(0, 4, 0)).steps());
	}

	@Test
	void goesAroundAWallTooHighToClimb() {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		for (int z = -2; z <= 2; z++) g.column(1, 1, z, 2);
		var r = PathFinder.find(g, START, new Goal(2, 1, 0));
		assertTrue(r.found());
		assertEquals(8, r.steps().size(), "around the end of the wall: 3 sideways, 2 across, 3 back");
		for (Pos p : r.steps()) assertFalse(p.x() == 1 && Math.abs(p.z()) <= 2, "through the wall at " + p);
	}

	@Test
	void goesThroughADoorway() {
		TestGrid g = wall().door(2, 1, 0, 0, 1);
		assertEquals(List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0)), PathFinder.find(g, START, new Goal(3, 1, 0)).steps());
	}

	@Test
	void doesNotGoThroughTheLeafOfADoor() {
		TestGrid g = wall().door(2, 1, 0, 1, 0);
		assertEquals(PathFinder.Failure.NO_ROUTE, PathFinder.find(g, START, new Goal(3, 1, 0)).failure());
		g.set(2, 1, 4, Cell.OPEN).set(2, 2, 4, Cell.OPEN);
		assertEquals(11, PathFinder.find(g, START, new Goal(3, 1, 0)).steps().size(), "around, through a gap 4 blocks to the side");
	}

	/** Across the whole ground, at 2 blocks to the east. */
	private static TestGrid wall() {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		for (int z = -5; z <= 5; z++) g.column(2, 1, z, 3);
		return g;
	}

	@Test
	void prefersFlatGroundOverABumpOfTheSameNumberOfSteps() {
		TestGrid g = TestGrid.flat(-5, 5, 0).set(1, 1, 0, Cell.SOLID);
		var r = PathFinder.find(g, START, new Goal(2, 1, 1));
		assertEquals(3, r.steps().size());
		for (Pos p : r.steps()) assertEquals(1, p.y());
	}

	@Test
	void walksAroundADipWhenThatIsFaster() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(1, 0, 0, Cell.OPEN).set(1, -1, 0, Cell.SOLID);
		assertEquals(List.of(new Pos(0, 1, 1), new Pos(1, 1, 1), new Pos(2, 1, 1), new Pos(2, 1, 0)),
			PathFinder.find(g, START, new Goal(2, 1, 0)).steps(), "four flat steps take less time than a drop and a climb");
	}

	@Test
	void avoidedBlocksAreNotWalkedThroughOrOn() {
		for (int y : new int[] {0, 1, 2}) {
			TestGrid g = TestGrid.flat(0, 2, 0);
			for (int z = 0; z <= 2; z++) g.set(1, y, z, Cell.AVOID);
			assertEquals(PathFinder.Failure.NO_ROUTE, PathFinder.find(g, START, new Goal(2, 1, 0)).failure(), "avoided at y=" + y);
		}
	}

	@Test
	void keepsAwayFromWhatHurts() {
		for (int y : new int[] {0, 1, 2}) {
			TestGrid g = TestGrid.flat(-5, 5, 0).set(2, y, 1, Cell.HARMFUL);
			assertEquals(AROUND, PathFinder.find(g, START, new Goal(4, 1, 0)).steps(), "beside the way at y=" + y);
		}
	}

	@Test
	void keepsAwayFromADropThatHurts() {
		assertEquals(AROUND, PathFinder.find(besideAPit(4), START, new Goal(4, 1, 0)).steps());
	}

	@Test
	void walksAlongADropThatDoesNotHurt() {
		assertEquals(4, PathFinder.find(besideAPit(3), START, new Goal(4, 1, 0)).steps().size(), "straight ahead");
	}

	@Test
	void walksAlongAnyDropWhenNoFallHurts() {
		assertEquals(4, PathFinder.find(besideAPit(30).withoutFallDamage(), START, new Goal(4, 1, 0)).steps().size(), "straight ahead");
	}

	@Test
	void walksPastDangerWhenThereIsNoOtherWay() {
		TestGrid g = TestGrid.flat(0, 2, 0);
		for (int x = 0; x <= 2; x++) g.set(x, 0, 1, Cell.HARMFUL);
		assertEquals(List.of(new Pos(1, 1, 0), new Pos(2, 1, 0)), PathFinder.find(g, START, new Goal(2, 1, 0)).steps());
	}

	@Test
	void keepsAwayFromWhereSomethingElseHurts() {
		TestGrid beside = TestGrid.flat(-5, 5, 0).hurting(new Pos(2, 1, 1));
		assertEquals(AROUND, PathFinder.find(beside, START, new Goal(4, 1, 0)).steps());
	}

	@Test
	void goesAroundDragonsBreathAndKeepsABlockAway() {
		Pos breath = new Pos(2, 1, 0);
		List<Pos> steps = PathFinder.find(TestGrid.flat(-5, 5, 0).breathing(breath), START, new Goal(4, 1, 0)).steps();
		assertFalse(steps.isEmpty());
		for (Pos step : steps) assertTrue(Math.max(Math.abs(step.x() - breath.x()), Math.abs(step.z() - breath.z())) > 1, step + " is beside it");
	}

	@Test
	void hasNoWayThroughDragonsBreathAlsoWithoutAnotherOne() {
		TestGrid ledge = new TestGrid(0, 4);
		for (int x = 0; x <= 4; x++) ledge.set(x, 0, 0, Cell.SOLID);
		Goal goal = new Goal(4, 1, 0);
		assertFalse(ledge.isBarredByBreath(world -> true), "without any");
		ledge.breathing(new Pos(2, 1, 0));
		PathFinder.Result none = PathFinder.find(ledge, START, goal);
		assertFalse(none.found());
		assertEquals(new Pos(1, 1, 0), none.nearest());
		assertTrue(ledge.isBarredByBreath(world -> PathFinder.find(world, START, goal).found()));
		ledge.column(3, 1, 0, 2);
		assertFalse(ledge.isBarredByBreath(world -> PathFinder.find(world, START, goal).found()), "a wall as well");
	}

	@Test
	void whoeverIsInDragonsBreathGetsOutAndNotIntoTheNextOne() {
		TestGrid ledge = new TestGrid(0, 5);
		for (int x = 0; x <= 5; x++) ledge.set(x, 0, 0, Cell.SOLID);
		ledge.breathing(START, new Pos(1, 1, 0), new Pos(4, 1, 0));
		assertEquals(List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0)), PathFinder.find(ledge, START, new Goal(3, 1, 0)).steps());
		assertFalse(PathFinder.find(ledge, START, new Goal(5, 1, 0)).found());
	}

	/** Between two shores, of which one is nearer. */
	@Test
	void swimsToAShoreWithoutDragonsBreath() {
		TestGrid pool = TestGrid.flat(-3, 3, 0);
		for (int x = -1; x <= 1; x++) pool.set(x, 0, 0, Cell.WATER).column(x, 1, 1, 2).column(x, 1, -1, 2);
		Pos start = new Pos(1, 0, 0);
		assertEquals(new Pos(2, 1, 0), PathFinder.ashore(pool, start).steps().getLast());
		assertEquals(new Pos(-2, 1, 0), PathFinder.ashore(pool.breathing(new Pos(2, 1, 0)), start).steps().getLast());
	}

	/** A wall across the way, with a gap in the middle where something hurts, and another one so far to the side. */
	@Test
	void walksThroughWhereSomethingElseHurtsWithoutAnotherWay() {
		Pos gap = new Pos(2, 1, 0);
		for (int side : new int[] {15, 0}) {
			TestGrid g = TestGrid.flat(-20, 20, 0).hurting(gap);
			for (int z = -20; z <= 20; z++) if (z != 0 && (side == 0 || z != side)) g.column(2, 1, z, 2);
			List<Pos> steps = PathFinder.find(g, START, new Goal(4, 1, 0)).steps();
			assertFalse(steps.isEmpty());
			assertEquals(side == 0, steps.contains(gap), "with another way " + side + " blocks to the side");
		}
	}

	@Test
	void unloadedBlocksAreNotWalkedThroughOrOn() {
		for (int y : new int[] {0, 1, 2}) {
			TestGrid g = TestGrid.flat(0, 2, 0);
			for (int z = 0; z <= 2; z++) g.set(1, y, z, Cell.UNLOADED);
			assertEquals(PathFinder.Failure.NO_ROUTE, PathFinder.find(g, START, new Goal(2, 1, 0)).failure(), "unloaded at y=" + y);
		}
	}

	@Test
	void startAndGoalMustBePlacesToStand() {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		assertEquals(PathFinder.Failure.START_NOT_STANDABLE, PathFinder.find(g, new Pos(0, 3, 0), Goal.at(START)).failure());
		assertEquals(PathFinder.Failure.GOAL_NOT_STANDABLE, PathFinder.find(g, START, new Goal(0, 3, 0)).failure());
		g.set(2, 2, 0, Cell.SOLID);
		assertEquals(PathFinder.Failure.GOAL_NOT_STANDABLE, PathFinder.find(g, START, new Goal(2, 1, 0)).failure(),
			"no room for the head");
	}

	@Test
	void saysWhenTheGoalIsNotLoaded() {
		TestGrid g = TestGrid.flat(0, 2, 0);
		assertEquals(PathFinder.Failure.GOAL_NOT_LOADED, PathFinder.find(g, START, new Goal(3, 1, 0)).failure());
	}

	@Test
	void saysWhenThereIsNoWayOutOfWhereThePlayerIs() {
		TestGrid g = new TestGrid(-5, 5).set(0, 0, 0, Cell.SOLID).set(2, 0, 0, Cell.SOLID);
		assertEquals(PathFinder.Failure.NO_WAY_OUT, PathFinder.find(g, START, new Goal(2, 1, 0)).failure());
	}

	@Test
	void withoutARouteItNamesTheNearestPlaceItCanReach() {
		TestGrid g = TestGrid.flat(0, 4, 0);
		for (int z = 0; z <= 4; z++) g.set(3, 1, z, Cell.AVOID);
		assertEquals(new Pos(2, 1, 3), PathFinder.find(g, new Pos(0, 1, 3), new Goal(4, 1, 3)).nearest());
	}

	@Test
	void withoutAHeightItEndsOnTheGroundAtTheTarget() {
		assertEquals(new Pos(2, 3, 0), PathFinder.find(stairway(new TestGrid(0, 3)), START, new Goal(2, null, 0)).steps().getLast());
	}

	@Test
	void withoutAHeightItEndsOnTheFloorReachedSoonest() {
		TestGrid g = stairway(TestGrid.flat(0, 3, 0)).set(3, 3, 0, Cell.SOLID);
		assertEquals(new Pos(3, 1, 0), PathFinder.find(g, START, new Goal(3, null, 0)).steps().getLast(),
			"five flat steps around and under the top take less time than three climbs");
	}

	@Test
	void withoutAHeightTheNearestPlaceIsMeasuredHorizontally() {
		assertEquals(new Pos(2, 3, 0), PathFinder.find(stairway(new TestGrid(0, 3)), START, new Goal(3, null, 0)).nearest());
	}

	@Test
	void givesUpAfterTheSearchLimit() {
		int half = 200;
		TestGrid g = TestGrid.flat(-half, half, 0);
		// A wall all the way across keeps the goal out of reach, so the search fills the floor until the limit.
		for (int z = -half; z <= half; z++) g.column(half - 1, 1, z, 2);
		assertEquals(PathFinder.Failure.TOO_FAR_TO_SEARCH, PathFinder.find(g, START, new Goal(half, 1, 0)).failure());
	}

	@Test
	void whoeverIsInWaterSwimsToTheShoreFromWhichTheyGetToTheGoal() {
		assertEquals(List.of(new Pos(2, 0, 0), new Pos(3, 0, 0), new Pos(4, 1, 0), new Pos(5, 1, 0)),
			PathFinder.find(river(), new Pos(1, 0, 0), new Goal(5, 1, 0)).steps(), "not to the nearer one");
	}

	@Test
	void whoeverIsInAWaterfallGetsUpOrDownItToTheGoal() {
		TestGrid cliff = cliffWithAWaterfall();
		Pos middle = new Pos(1, 3, 0);
		assertEquals(List.of(new Pos(1, 2, 0), new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0)), PathFinder.find(cliff, middle, new Goal(3, 1, 0)).steps());
		assertEquals(List.of(new Pos(1, 4, 0), new Pos(0, 4, 0), new Pos(0, 5, 1)), PathFinder.find(cliff, middle, new Goal(0, 5, 1)).steps());
	}

	/** Ground with a cliff 4 blocks high on it to the west, over which a stream falls into a pool. */
	private static TestGrid cliffWithAWaterfall() {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		for (int x = -5; x <= 0; x++) {
			for (int z = -5; z <= 5; z++) g.column(x, 1, z, 4);
		}
		g.set(0, 4, 0, Cell.WATER).set(1, 4, 0, Cell.WATER);
		for (int y = 1; y <= 3; y++) g.set(1, y, 0, Cell.WATERFALL);
		return g.set(2, 1, 0, Cell.WATER).set(1, 1, 1, Cell.WATER).set(1, 1, -1, Cell.WATER);
	}

	@Test
	void whoeverStandsDoesNotGoIntoWater() {
		assertEquals(PathFinder.Failure.NO_ROUTE, PathFinder.find(river(), START, new Goal(5, 1, 0)).failure());
	}

	@Test
	void waterIsNoGoalAndNotTheNearestPlace() {
		assertEquals(PathFinder.Failure.GOAL_NOT_STANDABLE, PathFinder.find(river(), new Pos(1, 0, 0), new Goal(3, 0, 0)).failure());
		var r = PathFinder.find(river(), new Pos(1, 0, 0), new Goal(3, null, 0));
		assertEquals(PathFinder.Failure.NO_ROUTE, r.failure());
		assertEquals(new Pos(4, 1, 0), r.nearest());
	}

	@Test
	void ashoreIsTheNearestPlaceToStand() {
		assertEquals(List.of(new Pos(0, 1, 0)), PathFinder.ashore(river(), new Pos(1, 0, 0)).steps());
	}

	@Test
	void ashoreIsThePlaceFromWhichTheyGoOnBestWhenThatIsKnown() {
		Pos start = new Pos(1, 0, 0);
		assertEquals(new Pos(4, 1, 0), PathFinder.ashore(river(), start, p -> 20 * Math.abs(10 - p.x())).steps().getLast(), "the other side");
		assertEquals(new Pos(0, 1, 0), PathFinder.ashore(river(), start, p -> Math.abs(10 - p.x())).steps().getLast(), "not worth it");
	}

	@Test
	void ashoreIsTheNearestPlaceWhereTheSeaGoesOnTowardTheTarget() {
		int half = 100;
		TestGrid sea = new TestGrid(-half, half);
		for (int x = -half; x <= half; x++) {
			for (int z = -half; z <= half; z++) sea.set(x, 0, z, x == -half ? Cell.SOLID : Cell.WATER);
		}
		Pos start = new Pos(-half + 20, 0, 0);
		assertEquals(new Pos(-half, 1, 0), PathFinder.ashore(sea, start, p -> 9 * Math.abs(1000 - p.x())).steps().getLast());
	}

	@Test
	void saysWhenThereIsNoShore() {
		TestGrid sea = new TestGrid(-5, 5);
		for (int x = -5; x <= 5; x++) {
			for (int z = -5; z <= 5; z++) sea.set(x, 0, z, Cell.WATER);
		}
		assertEquals(PathFinder.Failure.NO_SHORE, PathFinder.ashore(sea, new Pos(0, 0, 0)).failure());
		int half = 100;
		TestGrid wide = new TestGrid(-half, half);
		for (int x = -half; x <= half; x++) {
			for (int z = -half; z <= half; z++) wide.set(x, 0, z, Cell.WATER);
		}
		assertEquals(PathFinder.Failure.NO_SHORE, PathFinder.ashore(wide, new Pos(0, 0, 0)).failure(), "within the search limit");
	}

	@Test
	void whoeverSwimsTakesTheShortestWayPastWhatHurts() {
		TestGrid river = river();
		for (int z = -1; z <= 1; z++) river.set(0, 1, z, Cell.HARMFUL);
		assertEquals(List.of(new Pos(1, 0, -1), new Pos(1, 0, -2), new Pos(0, 1, -2)), PathFinder.ashore(river, new Pos(1, 0, 0)).steps());
	}

	@Test
	void awayIsTheNearestPlaceWithNothingBesideItThatHurts() {
		TestGrid bank = TestGrid.flat(-5, 6, 0);
		for (int z = -5; z <= 6; z++) bank.set(1, 0, z, Cell.HARMFUL);
		assertEquals(List.of(new Pos(3, 1, 0)), PathFinder.away(bank, new Pos(2, 1, 0)).steps());
		assertEquals(List.of(), PathFinder.away(bank, new Pos(3, 1, 0)).steps(), "there already");
		assertEquals(PathFinder.Failure.START_NOT_STANDABLE, PathFinder.away(bank, new Pos(1, 1, 0)).failure());
		assertEquals(2, PathFinder.away(TestGrid.flat(-5, 5, 0).hurting(START), START).steps().size(), "out of where something else hurts");
	}

	@Test
	void awayIsNoLongWalk() {
		int far = 100;
		TestGrid causeway = new TestGrid(-far, far);
		for (int z = -far; z <= far; z++) {
			for (int x = -1; x <= 1; x++) causeway.set(x, 0, z, x == 0 ? Cell.SOLID : Cell.HARMFUL);
		}
		assertFalse(PathFinder.away(causeway, new Pos(0, 1, 0)).found());
	}

	@Test
	void whoLooksForAnyPlaceSetsOutFromTheWaterOnlyWhenThatIsAllowed() {
		Pos swimming = new Pos(1, 0, 0);
		Goal shore = new Goal(5, 1, 0);
		assertEquals(PathFinder.Failure.START_NOT_STANDABLE, PathFinder.search(river(), swimming, shore, 100).failure());
		assertEquals(new Pos(5, 1, 0), PathFinder.searchAfloat(river(), swimming, shore, 100).steps().getLast());
		assertEquals(PathFinder.Failure.START_NOT_STANDABLE, PathFinder.searchAfloat(river(), new Pos(5, 3, 0), shore, 100).failure(), "in the air");
	}

	@Test
	void toWaterIsTheNearestPlaceInIt() {
		TestGrid deep = river();
		for (int x = 1; x <= 3; x++) deep.set(x, -1, 0, Cell.WATER);
		assertEquals(List.of(new Pos(4, 1, 0), new Pos(3, 0, 0)), PathFinder.toWater(deep, new Pos(5, 1, 0)).steps());
		assertFalse(PathFinder.toWater(TestGrid.flat(-5, 5, 0), new Pos(0, 1, 0)).found());
	}

	@Test
	void aSearchForMoreThanOnePlaceSetsOutOnlyFromAPlaceToStand() {
		assertEquals(PathFinder.Failure.START_NOT_STANDABLE, PathFinder.search(river(), new Pos(1, 0, 0), new Goal(5, 1, 0), 100).failure());
	}

	/** Three blocks wide, from the north to the south. */
	private static TestGrid river() {
		TestGrid g = TestGrid.flat(-5, 6, 0);
		for (int x = 1; x <= 3; x++) {
			for (int z = -5; z <= 6; z++) g.set(x, 0, z, Cell.WATER);
		}
		return g;
	}

	@Test
	void tooFarIsMeasuredHorizontally() {
		Pos from = new Pos(12, 1, -5);
		assertFalse(PathFinder.tooFar(from, new Goal(12 + PathFinder.MAX_DISTANCE, 200, -5)));
		assertTrue(PathFinder.tooFar(from, new Goal(12 + PathFinder.MAX_DISTANCE, 1, -4)));
	}

	@Test
	void theStepsToAGoalCountTheHeightOnlyWhenItIsNamed() {
		Pos from = new Pos(12, 1, -5);
		assertEquals(5, new Goal(10, 1, -8).steps(from));
		assertEquals(50, new Goal(10, 51, -8).steps(from));
		assertEquals(5, new Goal(10, null, -8).steps(from));
	}

	/** Flat ground with a pit to the south of the straight way east. */
	private static TestGrid besideAPit(int depth) {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		for (int x = 1; x <= 3; x++) g.set(x, 0, 1, Cell.OPEN).set(x, -depth, 1, Cell.SOLID);
		return g;
	}

	/** Steps up from the start to the east, up to x = 2. */
	private static TestGrid stairway(TestGrid g) {
		return g.set(0, 0, 0, Cell.SOLID).set(1, 1, 0, Cell.SOLID).set(2, 2, 0, Cell.SOLID);
	}

	/** A target that is wherever nobody is within three blocks of the start, rather in the west, and that keeps away from the block next to it. */
	private static final PathFinder.Target FAR_FROM_THE_START = new PathFinder.Target() {
		@Override
		public boolean reachedAt(Pos p) {
			return distance(p) <= 0;
		}

		@Override
		public double distance(Pos p) {
			return 3 - p.stepsToColumn(START);
		}

		@Override
		public double estimate(Pos p) {
			return p.x();
		}

		@Override
		public double factor(Pos p) {
			return p.equals(START.offset(-1, 0, 0)) ? 5 : 1;
		}
	};

	@Test
	void searchesForAnyPlaceThatWillDo() {
		assertEquals(List.of(new Pos(0, 1, -1), new Pos(-1, 1, -1), new Pos(-2, 1, -1)),
			PathFinder.search(TestGrid.flat(-5, 5, 0), START, FAR_FROM_THE_START, 100).steps());
	}

	@Test
	void triesNoMorePlacesThanAllowed() {
		var r = PathFinder.search(TestGrid.flat(-5, 5, 0), START, FAR_FROM_THE_START, 3);
		assertEquals(PathFinder.Failure.TOO_FAR_TO_SEARCH, r.failure());
		assertEquals(1, r.nearest().stepsToColumn(START), "the farthest one that was tried");
	}

	@Test
	void searchesOnlyFromAPlaceToStand() {
		assertEquals(PathFinder.Failure.START_NOT_STANDABLE,
			PathFinder.search(TestGrid.flat(-5, 5, 0), START.up(1), FAR_FROM_THE_START, 100).failure());
	}

	@Test
	void aSearchInPartsFindsTheSame() {
		Grid ground = TestGrid.flat(-5, 5, 0);
		var parts = new PathFinder.Search(ground, START, FAR_FROM_THE_START, 100);
		PathFinder.Result end = null;
		int times = 0;
		while (end == null) {
			end = parts.goOn(() -> false);
			times++;
		}
		assertEquals(PathFinder.search(ground, START, FAR_FROM_THE_START, 100), end);
		assertTrue(times > 3, "it tries one place at a time without more time, and the way there has three, but it took " + times);
	}

	/** Ground with a doorway that takes longer to go through from the west to the east, and where no route can end. */
	record Toll(Grid ground, Pos place, double delay) implements Grid {
		/** On flat ground. */
		Toll(Pos place, double delay) {
			this(TestGrid.flat(-5, 5, 0), place, delay);
		}

		@Override
		public Cell cell(int x, int y, int z) {
			return x == place.x() && z == place.z() && (y == place.y() || y == place.y() + 1) ? Cell.doorway(0, 0) : ground.cell(x, y, z);
		}

		@Override
		public boolean canEndAt(Pos p) {
			return !p.equals(place);
		}

		@Override
		public double delay(Pos before, Pos p, Pos next) {
			return p.equals(place) && p.offset(-1, 0, 0).equals(before) && p.offset(1, 0, 0).equals(next) ? delay : 0;
		}
	}

	@Test
	void goesAroundWhatTakesLongerThanTheDetour() {
		Pos toll = START.offset(1, 0, 0);
		double detour = 2 * Moves.ticks(0);
		assertEquals(2, PathFinder.find(new Toll(toll, detour - 1), START, new Goal(2, 1, 0)).steps().size());
		assertEquals(4, PathFinder.find(new Toll(toll, detour + 1), START, new Goal(2, 1, 0)).steps().size());
		assertEquals(4, PathFinder.find(new Toll(toll, Double.POSITIVE_INFINITY), START, new Goal(2, 1, 0)).steps().size(), "never straight through");
	}

	/** A corridor that begins right behind a doorway one block to the east of the start, and leads to the south up to {@link #CORRIDOR_END}. Nobody gets in anywhere else. */
	private static TestGrid corridorBehindADoorway() {
		TestGrid g = TestGrid.flat(-5, 5, 0).column(2, 1, -1, 3).column(3, 1, 0, 3).column(2, 1, 4, 3);
		for (int z = 1; z <= 3; z++) g.column(1, 1, z, 3).column(3, 1, z, 3);
		return g;
	}

	private static final Pos CORRIDOR_END = new Pos(2, 1, 3);

	private static List<Pos> inTheCorridor(Pos... before) {
		return Stream.concat(Stream.of(before), Stream.of(new Pos(2, 1, 0), new Pos(2, 1, 1), new Pos(2, 1, 2), CORRIDOR_END)).toList();
	}

	/** From the place to the northwest of the doorway it is as far into it over the north as over the west, and the west is nearer to the straight line. */
	@Test
	void whereOneCannotGoOnFromADoorwayItComesInFromAnotherSide() {
		Pos doorway = START.offset(1, 0, 0);
		Pos start = START.offset(0, 0, -1);
		List<Pos> overTheNorth = inTheCorridor(doorway.offset(0, 0, -1), doorway);
		assertEquals(overTheNorth, PathFinder.find(new Toll(corridorBehindADoorway(), doorway, Double.POSITIVE_INFINITY), start, Goal.at(CORRIDOR_END)).steps());
		var quicker = PathFinder.find(new Toll(corridorBehindADoorway(), doorway, 1), start, Goal.at(CORRIDOR_END));
		assertEquals(overTheNorth, quicker.steps(), "where it only takes longer");
		assertEquals(6 * Moves.ticks(0), quicker.ticks());
	}

	/** Such as to close the door in between. */
	@Test
	void itTurnsRoundBehindADoorwayWhenThatIsTheOnlyWay() {
		Pos doorway = START.offset(1, 0, 0);
		TestGrid ground = corridorBehindADoorway().column(0, 1, -1, 3).column(1, 1, -2, 3);
		Grid toll = new Toll(ground, doorway, Double.POSITIVE_INFINITY);
		assertEquals(inTheCorridor(doorway, doorway.offset(0, 0, -1), doorway), PathFinder.find(toll, START, Goal.at(CORRIDOR_END)).steps());
		ground.column(1, 1, -1, 3);
		assertEquals(PathFinder.Failure.NO_ROUTE, PathFinder.find(toll, START, Goal.at(CORRIDOR_END)).failure(), "without room to turn");
	}

	@Test
	void endsOnlyWhereARouteCanEnd() {
		Pos toll = START.offset(2, 0, 0);
		Grid g = new Toll(toll, 0);
		assertEquals(PathFinder.Failure.GOAL_NOT_STANDABLE, PathFinder.find(g, START, Goal.at(toll)).failure());
		var r = PathFinder.find(g, START, new Goal(toll.x(), null, toll.z()));
		assertEquals(PathFinder.Failure.NO_ROUTE, r.failure(), "without a height");
		assertEquals(1, r.nearest().stepsToColumn(toll), "the nearest place is another one");
	}

	@Test
	void twoWaysMakeOneUnlessThereIsNone() {
		Grid g = TestGrid.flat(-5, 5, 0);
		Pos middle = START.offset(2, 0, 0);
		Pos end = middle.offset(0, 0, 2);
		var first = PathFinder.find(g, START, Goal.at(middle));
		var next = PathFinder.find(g, middle, Goal.at(end));
		var none = PathFinder.find(g, middle, Goal.at(end.up(1)));
		assertEquals(List.of(START.offset(1, 0, 0), middle, middle.offset(0, 0, 1), end), first.then(next).steps());
		assertTrue(first.then(next).found());
		assertEquals(none, first.then(none));
		assertEquals(none, none.then(next));
	}

	@Test
	void aRouteTellsHowLongItTakes() {
		Grid g = TestGrid.flat(-5, 5, 0);
		Pos middle = START.offset(2, 0, 0);
		var first = PathFinder.find(g, START, Goal.at(middle));
		var next = PathFinder.find(g, middle, Goal.at(middle.offset(0, 0, 3)));
		assertEquals(2 * Moves.ticks(0), first.ticks());
		assertEquals(5 * Moves.ticks(0), first.then(next).ticks());
		assertEquals(0, PathFinder.find(g, START, Goal.at(middle.up(1))).ticks(), "without a route");
	}
}
