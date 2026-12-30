package wayfarer.core.going;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartWayTest {
	private static final int FAR = PathFinder.MAX_DISTANCE;
	private static final Pos START = east(0);

	private static Pos east(int x) {
		return new Pos(x, 1, 0);
	}

	private static RouteSearch.Found find(TestGrid world, Pos start, Goal goal) {
		return new RouteSearch().findPart(world, _ -> null, Lift.NONE, start, goal);
	}

	private static void ends(Pos end, int left, RouteSearch.Found found) {
		assertEquals(end, found.route().places().getLast());
		assertEquals(left, found.route().left());
	}

	private static void none(PathFinder.Failure why, RouteSearch.Found found) {
		assertNull(found.route());
		assertEquals(why, found.result().failure());
	}

	@Test
	void whatIsNearEnoughIsReachedInOneCallAndTheRestInParts() {
		TestGrid world = TestGrid.flat(-5, 2 * FAR, 0);
		ends(east(FAR), 0, find(world, START, Goal.at(east(FAR))));
		ends(east(FAR), 40, find(world, START, Goal.at(east(FAR + 40))));
		ends(east(FAR + 40), 0, find(world, east(FAR), Goal.at(east(FAR + 40))));
	}

	@Test
	void thePlaceToStopIsOneWhereNothingHappensToThePlayer() {
		TestGrid world = TestGrid.flat(-5, 2 * FAR, 0).door(FAR, 1, 0, 0, 1).set(FAR + 2, 0, 1, Cell.HARMFUL);
		assertFalse(PartWay.mayStop(world, east(FAR)), "in a doorway");
		assertFalse(PartWay.mayStop(world, east(FAR + 1)), "beside something that hurts");
		assertTrue(PartWay.mayStop(world, east(FAR + 4)));
		assertFalse(PartWay.mayStop(world.set(5, 1, 0, Cell.WATER), east(5)), "in the water");
		world.set(9, 1, 0, Cell.climbable(0, 0)).set(9, 2, 0, Cell.climbable(0, 0));
		assertTrue(PartWay.mayStop(world, east(9)), "at the foot of vines");
		assertFalse(PartWay.mayStop(world, east(9).up(1)), "hanging on them");
	}

	/** A passage one block wide, so that the way leads through all of it. */
	@Test
	void theWayGoesOnToTheNextPlaceToStop() {
		TestGrid world = TestGrid.flat(-5, 2 * FAR, 0);
		for (int x = FAR - 2; x <= FAR + 5; x++) world.column(x, 1, -1, 3).column(x, 1, 1, 3);
		for (int z = -5; z <= 2 * FAR; z++) {
			if (z != 0) world.column(FAR, 1, z, 3);
		}
		world.door(FAR, 1, 0, 0, 1);
		ends(east(FAR + 1), 39, find(world, START, Goal.at(east(FAR + 40))));
		ends(east(FAR + 1), 0, find(world, START, Goal.at(east(FAR + 1))));
	}

	/** Behind a wall whose only gap is so far away that the player is farther from the goal there than at the start. */
	@Test
	void whereTheWayLeadsAwayAtFirstEachCallStillEndsNearerToTheGoal() {
		int gap = -FAR - 6;
		TestGrid world = TestGrid.flat(gap - 4, FAR + 20, 0);
		for (int z = gap + 1; z <= FAR + 20; z++) world.column(1, 1, z, 3);
		Goal goal = Goal.at(east(FAR + 16));
		Pos at = START;
		for (int calls = 1; !goal.reachedAt(at); calls++) {
			assertTrue(calls <= 3, "at " + at);
			Pos end = find(world, at, goal).route().places().getLast();
			assertTrue(goal.distance(end) < goal.distance(at), "from " + at + " to " + end);
			at = end;
		}
	}

	@Test
	void towardWhatIsNotLoadedItLeadsAsNearAsIsKnown() {
		TestGrid small = TestGrid.flat(-5, 40, 0);
		ends(east(40), 60, find(small, START, Goal.at(east(100))));
		ends(east(40), 10, find(small, START, new Goal(50, null, 0)));
		none(PathFinder.Failure.NO_ROUTE, find(small, east(40), Goal.at(east(100))));
		ends(east(FAR), 200 - FAR, find(TestGrid.flat(-5, 90, 0), START, Goal.at(east(200))));
	}

	/** The nearest place of all is beside something that hurts. */
	@Test
	void whereNobodyKnowsTheWayItEndsAtTheLastPlaceToStop() {
		TestGrid world = TestGrid.flat(-5, 40, 0);
		for (int z = -5; z <= 40; z++) world.set(40, 0, z, Cell.HARMFUL);
		RouteSearch.Found found = find(world, START, Goal.at(east(100)));
		ends(east(38), 62, found);
		none(PathFinder.Failure.NO_ROUTE, find(world, east(38), Goal.at(east(100))));
	}

	@Test
	void whoCannotGetOutOrHasNoShoreHearsThat() {
		TestGrid pit = TestGrid.flat(-5, 40, 0);
		for (int side = -2; side <= 2; side++) pit.column(-2, 1, side, 3).column(2, 1, side, 3).column(side, 1, -2, 3).column(side, 1, 2, 3);
		none(PathFinder.Failure.NO_WAY_OUT, find(pit, new Pos(1, 1, 0), Goal.at(east(100))));

		TestGrid sea = TestGrid.flat(-5, 5, -1);
		for (int x = -5; x <= 5; x++) {
			for (int z = -5; z <= 5; z++) sea.set(x, 0, z, Cell.WATER);
		}
		none(PathFinder.Failure.NO_SHORE, find(sea, new Pos(0, 0, 0), Goal.at(east(100))));
	}

	/** On top of a pillar, on ground with more places than a search tries. */
	@Test
	void atTheSearchLimitOnlyAFarGoalIsApproached() {
		TestGrid world = TestGrid.flat(-90, 110, 0).column(100, 1, 0, 5).column(50, 1, 0, 5);
		RouteSearch.Found found = find(world, START, new Goal(100, 6, 0));
		ends(east(FAR), 100 - FAR, found);
		none(PathFinder.Failure.TOO_FAR_TO_SEARCH, find(world, START, new Goal(50, 6, 0)));
	}

	@Test
	void whatIsKnownToHaveNoWayIsNotApproached() {
		none(PathFinder.Failure.NO_ROUTE, find(TestGrid.flat(-5, 100, 0).column(90, 1, 0, 5), START, new Goal(90, 6, 0)));
	}

	@Test
	void aDoorThatStaysClosedOnTheWayThereIsNamed() {
		Door plain = DoorScene.door(0, 0);
		Door torch = new Door(plain.pos(), "oak_door", plain.closed(), plain.open(), true, Set.of(), "wall_torch at 0,2,-1");
		DoorScene scene = DoorScene.of(torch);
		RouteSearch search = new RouteSearch();
		none(PathFinder.Failure.NO_ROUTE, search.findPart(scene.world, scene::closed, scene.lift, DoorScene.START, new Goal(0, 1, 50)));
		assertEquals("ERR NO_PATH | no way; oak_door at 0,1,0 stays closed, because wall_torch at 0,2,-1 would come off or down with it; switch_block opens"
			+ " it all the same | hint=look around", search.withReasons(ToolResult.error(ErrorCode.NO_PATH, "no way", "look around")).text());
	}
}
