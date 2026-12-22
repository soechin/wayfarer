package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathFinderTest {
	private static final Pos START = new Pos(0, 1, 0);

	@Test
	void walksStraightOnFlatGround() {
		var r = PathFinder.find(TestGrid.flat(-5, 5, 0), START, new Pos(3, 1, 0));
		assertEquals(List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0)), r.steps());
	}

	@Test
	void standingOnTheGoalIsAnEmptyRoute() {
		var r = PathFinder.find(TestGrid.flat(-5, 5, 0), START, START);
		assertTrue(r.found());
		assertEquals(List.of(), r.steps());
	}

	@Test
	void goesAroundAWallTooHighToClimb() {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		for (int z = -2; z <= 2; z++) g.column(1, 1, z, 2);
		var r = PathFinder.find(g, START, new Pos(2, 1, 0));
		assertTrue(r.found());
		assertEquals(8, r.steps().size(), "around the end of the wall: 3 sideways, 2 across, 3 back");
		for (Pos p : r.steps()) assertFalse(p.x() == 1 && Math.abs(p.z()) <= 2, "through the wall at " + p);
	}

	@Test
	void stepsUpOneBlock() {
		TestGrid g = TestGrid.flat(-5, 5, 0).set(1, 1, 0, Cell.SOLID);
		assertEquals(List.of(new Pos(1, 2, 0)), PathFinder.find(g, START, new Pos(1, 2, 0)).steps());
	}

	@Test
	void noStepUpWithoutHeadroomForTheJump() {
		// A ceiling over both places the step can be climbed from.
		TestGrid g = TestGrid.flat(0, 1, 0).set(1, 1, 0, Cell.SOLID).set(0, 3, 0, Cell.SOLID).set(1, 3, 1, Cell.SOLID);
		assertEquals(PathFinder.Failure.NO_ROUTE, PathFinder.find(g, START, new Pos(1, 2, 0)).failure());
	}

	@Test
	void dropsUpToThreeBlocks() {
		TestGrid g = new TestGrid(0, 1).set(0, 0, 0, Cell.SOLID).set(1, -3, 0, Cell.SOLID);
		assertEquals(List.of(new Pos(1, -2, 0)), PathFinder.find(g, START, new Pos(1, -2, 0)).steps());
	}

	@Test
	void doesNotDropFourBlocks() {
		TestGrid g = new TestGrid(0, 1).set(0, 0, 0, Cell.SOLID).set(1, -4, 0, Cell.SOLID);
		assertEquals(PathFinder.Failure.NO_ROUTE, PathFinder.find(g, START, new Pos(1, -3, 0)).failure());
	}

	@Test
	void doesNotStepOffALedgeWithoutHeadroom() {
		TestGrid g = new TestGrid(0, 1).set(0, 0, 0, Cell.SOLID).set(1, -1, 0, Cell.SOLID).set(1, 2, 0, Cell.SOLID);
		assertEquals(PathFinder.Failure.NO_ROUTE, PathFinder.find(g, START, new Pos(1, 0, 0)).failure());
	}

	@Test
	void doesNotFallIntoWhatItAvoids() {
		TestGrid g = new TestGrid(0, 1).set(0, 0, 0, Cell.SOLID).set(1, 0, 0, Cell.AVOID).set(1, -3, 0, Cell.SOLID);
		assertEquals(PathFinder.Failure.NO_ROUTE, PathFinder.find(g, START, new Pos(1, -2, 0)).failure());
	}

	@Test
	void prefersFlatGroundOverABumpOfTheSameNumberOfSteps() {
		TestGrid g = TestGrid.flat(-5, 5, 0).set(1, 1, 0, Cell.SOLID);
		var r = PathFinder.find(g, START, new Pos(2, 1, 1));
		assertEquals(3, r.steps().size());
		for (Pos p : r.steps()) assertEquals(1, p.y());
	}

	@Test
	void findsTheFastestRouteOnRandomGround() {
		Random random = new Random(1);
		int found = 0;
		for (int map = 0; map < 200; map++) {
			TestGrid g = new TestGrid(0, 6);
			int[][] height = new int[7][7];
			for (int x = 0; x <= 6; x++) {
				for (int z = 0; z <= 6; z++) g.column(x, 0, z, height[x][z] = 1 + random.nextInt(4));
			}
			Pos start = new Pos(0, height[0][0], 0);
			Pos goal = new Pos(6, height[6][6], 6);
			Double fastest = costs(g, start).get(goal);
			PathFinder.Result r = PathFinder.find(g, start, goal);
			assertEquals(fastest != null, r.found(), "map " + map);
			if (fastest == null) continue;
			found++;
			double cost = 0;
			Pos at = start;
			for (Pos next : r.steps()) {
				cost += PathFinder.ticks(next.y() - at.y());
				at = next;
			}
			assertEquals(fastest, cost, 1e-9, "map " + map);
		}
		assertTrue(found > 100, "too few maps with a route: " + found);
	}

	/** The cost of the fastest way to every place in reach, by trying every move until nothing gets faster. */
	private static Map<Pos, Double> costs(Grid grid, Pos start) {
		Map<Pos, Double> costs = new HashMap<>(Map.of(start, 0.0));
		Deque<Pos> changed = new ArrayDeque<>(List.of(start));
		while (!changed.isEmpty()) {
			Pos p = changed.poll();
			for (Pos next : PathFinder.moves(grid, p)) {
				double cost = costs.get(p) + PathFinder.ticks(next.y() - p.y());
				if (cost >= costs.getOrDefault(next, Double.MAX_VALUE)) continue;
				costs.put(next, cost);
				changed.add(next);
			}
		}
		return costs;
	}

	@Test
	void deeperDropsCostMoreAndEveryMoveCostsAtLeastAFlatStep() {
		assertTrue(PathFinder.ticks(0) < PathFinder.ticks(-1));
		assertTrue(PathFinder.ticks(-1) < PathFinder.ticks(-2));
		assertTrue(PathFinder.ticks(-2) < PathFinder.ticks(-3));
		assertTrue(PathFinder.ticks(0) < PathFinder.ticks(1));
	}

	@Test
	void avoidedBlocksAreNotWalkedThroughOrOn() {
		for (int y : new int[] {0, 1, 2}) {
			TestGrid g = TestGrid.flat(0, 2, 0);
			for (int z = 0; z <= 2; z++) g.set(1, y, z, Cell.AVOID);
			assertEquals(PathFinder.Failure.NO_ROUTE, PathFinder.find(g, START, new Pos(2, 1, 0)).failure(), "avoided at y=" + y);
		}
	}

	@Test
	void unloadedBlocksAreNotWalkedThroughOrOn() {
		for (int y : new int[] {0, 1, 2}) {
			TestGrid g = TestGrid.flat(0, 2, 0);
			for (int z = 0; z <= 2; z++) g.set(1, y, z, Cell.UNLOADED);
			assertEquals(PathFinder.Failure.NO_ROUTE, PathFinder.find(g, START, new Pos(2, 1, 0)).failure(), "unloaded at y=" + y);
		}
	}

	@Test
	void startAndGoalMustBePlacesToStand() {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		assertEquals(PathFinder.Failure.START_NOT_STANDABLE, PathFinder.find(g, new Pos(0, 3, 0), START).failure());
		assertEquals(PathFinder.Failure.GOAL_NOT_STANDABLE, PathFinder.find(g, START, new Pos(0, 3, 0)).failure());
		g.set(2, 2, 0, Cell.SOLID);
		assertEquals(PathFinder.Failure.GOAL_NOT_STANDABLE, PathFinder.find(g, START, new Pos(2, 1, 0)).failure(),
			"no room for the head");
	}

	@Test
	void givesUpAfterTheSearchLimit() {
		int half = 200;
		TestGrid g = TestGrid.flat(-half, half, 0);
		// A wall all the way across keeps the goal out of reach, so the search fills the floor until the limit.
		for (int z = -half; z <= half; z++) g.column(half - 1, 1, z, 2);
		assertEquals(PathFinder.Failure.TOO_FAR_TO_SEARCH, PathFinder.find(g, START, new Pos(half, 1, 0)).failure());
	}

	@Test
	void tooFarIsMeasuredHorizontally() {
		assertFalse(PathFinder.tooFar(START, new Pos(PathFinder.MAX_DISTANCE, 200, 0)));
		assertTrue(PathFinder.tooFar(START, new Pos(PathFinder.MAX_DISTANCE, 1, 1)));
	}
}
