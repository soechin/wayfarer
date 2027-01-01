package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GridTest {
	private static final Pos IN = new Pos(0, 0, 0);
	private static final Pos ABOVE = new Pos(0, 1, 0);

	private final TestGrid grid = new TestGrid(0, 1);

	@Test
	void theFeetAreAboveAFullBlockButInsideAPartialOne() {
		grid.set(0, 0, 0, Cell.SOLID);
		assertEquals(1, grid.floor(ABOVE));
		assertEquals(Double.NaN, grid.floor(IN));
		grid.set(0, 0, 0, Cell.floor(0.5));
		assertEquals(0.5, grid.floor(IN));
		assertEquals(Double.NaN, grid.floor(ABOVE));
	}

	@Test
	void aPartialBlockNeedsRoomForTheWholeBodyAboveItsTop() {
		grid.set(0, 0, 0, Cell.floor(0.5)).set(0, 2, 0, Cell.SOLID);
		assertFalse(grid.standable(IN), "1.5 blocks of room");
		grid.set(0, 0, 0, Cell.floor(0.125));
		assertTrue(grid.standable(IN), "1.875 blocks of room");
	}

	@Test
	void whoLeansOutOverAnEdgeNeedsRoomThereAndNothingToStandOn() {
		Pos east = new Pos(1, 0, 0);
		TestGrid drop = new TestGrid(0, 3).set(0, 0, 0, Cell.SOLID);
		assertTrue(drop.isEdge(ABOVE, east));
		assertFalse(new TestGrid(0, 3).set(0, 0, 0, Cell.SOLID).set(1, 0, 0, Cell.SOLID).isEdge(ABOVE, east), "the floor goes on");
		assertFalse(new TestGrid(0, 3).set(0, 0, 0, Cell.SOLID).set(1, 1, 0, Cell.SOLID).isEdge(ABOVE, east), "a wall beside the feet");
		assertFalse(new TestGrid(0, 3).set(0, 0, 0, Cell.SOLID).set(1, 2, 0, Cell.SOLID).isEdge(ABOVE, east), "a wall beside the head");
	}

	@Test
	void otherBlocksChangeNothingElse() {
		Grid world = new Grid() {
			@Override
			public Cell cell(int x, int y, int z) {
				return Cell.OPEN;
			}

			@Override
			public boolean hurts(int x, int y, int z) {
				return true;
			}

			@Override
			public Fumes breath() {
				return IN::equals;
			}

			@Override
			public boolean canEndAt(Pos place) {
				return false;
			}

			@Override
			public double delay(Pos before, Pos place, Pos next) {
				return 7;
			}

			@Override
			public int mostLift() {
				return 2;
			}

			@Override
			public double lift(Pos foot, int blocks) {
				return 30;
			}

			@Override
			public int mostDrop() {
				return 100;
			}

			@Override
			public boolean sparesHealth() {
				return false;
			}
		};
		Grid changed = world.with((_, _, _) -> Cell.SOLID).withoutDoorways();
		assertEquals(Cell.SOLID, changed.cell(IN));
		assertTrue(changed.hurts(IN));
		assertTrue(changed.breath().reach(IN));
		assertFalse(changed.throughBreath().breath().reach(IN));
		assertTrue(changed.throughBreath().hurts(IN), "what else hurts");
		assertFalse(changed.canEndAt(IN));
		assertEquals(7, changed.delay(null, IN, ABOVE));
		assertEquals(2, changed.mostLift());
		assertEquals(30, changed.lift(IN, 1));
		assertEquals(100, changed.mostDrop());
		assertFalse(changed.sparesHealth());
		assertEquals(Body.MAX_DROP, world.andBack().mostDrop(), "nobody walks back up from farther down");
	}

	@Test
	void aPlayerInAPortalCanStandInAllOfItButNotInAnother() {
		TestGrid level = new TestGrid(0, 3);
		for (int x : new int[] {0, 1, 3}) level.set(x, 0, 0, Cell.SOLID).set(x, 1, 0, Cell.PORTAL).set(x, 2, 0, Cell.PORTAL).set(x, 3, 0, Cell.PORTAL);
		Pos half = new Pos(1, 1, 0);
		Pos other = new Pos(3, 1, 0);
		assertFalse(level.standable(ABOVE));
		assertFalse(level.leaving(ABOVE.offset(0, 0, 1)).standable(ABOVE), "from beside it");
		Grid leaving = level.leaving(ABOVE);
		assertTrue(leaving.standable(ABOVE));
		assertTrue(leaving.standable(half), "the other half of the portal");
		assertEquals(Cell.OPEN, leaving.cell(half.up(2)), "above the head");
		assertFalse(leaving.standable(other), "another portal");
		assertTrue(level.leaving(other).standable(other));
	}

	@Test
	void theWayOutOfAPortalCanLeadThroughItsOtherHalf() {
		TestGrid level = TestGrid.flat(-3, 4, 0);
		// Walls all around the portal, but for the block in front of its other half.
		for (int x = -1; x <= 2; x++) level.column(x, 1, -1, 4).column(x, 1, 1, 4);
		level.column(-1, 1, 0, 4).column(2, 1, 0, 4);
		for (int x = 0; x <= 1; x++) {
			for (int y = 1; y <= 3; y++) level.set(x, y, 0, Cell.PORTAL);
		}
		for (int y = 1; y <= 2; y++) level.set(1, y, 1, Cell.OPEN);
		PathFinder.Result way = PathFinder.find(level.leaving(ABOVE), ABOVE, Goal.at(new Pos(1, 1, 2)));
		assertEquals(List.of(new Pos(1, 1, 0), new Pos(1, 1, 1), new Pos(1, 1, 2)), way.steps());
	}

	@Test
	void aPlayerInAFireStandsThereButOthersDoNot() {
		for (int x = 0; x <= 1; x++) grid.set(x, 0, 0, Cell.SOLID).set(x, 1, 0, Cell.HARMFUL);
		Grid leaving = grid.leaving(ABOVE);
		assertTrue(leaving.standable(ABOVE));
		assertFalse(leaving.standable(new Pos(1, 1, 0)), "the fire beside it");
	}

	@Test
	void soDoesWhoPutsOutTheFiresInTheWay() {
		TestGrid fires = TestGrid.flat(-2, 2, 0).set(0, 1, 0, Cell.FIRE).set(1, 1, 0, Cell.FIRE);
		assertTrue(fires.leaving(new Pos(0, 1, 0)).standable(new Pos(0, 1, 0)));
		assertFalse(fires.leaving(new Pos(0, 1, 0)).standable(new Pos(1, 1, 0)));
	}

	@Test
	void onARouteWithoutTheFiresInTheWayThereIsRoomWhereTheyAre() {
		Grid route = TestGrid.flat(-2, 2, 0).set(0, 1, 0, Cell.FIRE).set(1, 1, 0, Cell.HARMFUL).puttingOut();
		assertTrue(route.standable(new Pos(0, 1, 0)));
		assertFalse(route.standable(new Pos(1, 1, 0)), "what else hurts stays");
	}

	@Test
	void aPlayerInACobwebStandsThereButOthersDoNot() {
		for (int x = 0; x <= 1; x++) grid.set(x, 0, 0, Cell.SOLID).set(x, 1, 0, Cell.COBWEB).set(x, 2, 0, Cell.COBWEB).set(x, 3, 0, Cell.COBWEB);
		Grid leaving = grid.leaving(ABOVE);
		assertTrue(leaving.standable(ABOVE));
		assertFalse(leaving.standable(new Pos(1, 1, 0)), "the cobweb beside it");
		assertEquals(Cell.COBWEB, leaving.cell(ABOVE.up(2)), "above the head");
	}

	@Test
	void whatHurtsBelowTheFeetOrAboveTheHeadStaysAvoided() {
		for (int y = 0; y <= 3; y++) grid.set(0, y, 0, Cell.HARMFUL);
		Grid leaving = grid.leaving(ABOVE);
		assertEquals(Cell.HARMFUL, leaving.cell(IN));
		assertEquals(Cell.OPEN, leaving.cell(ABOVE.up(1)), "at the head");
		assertEquals(Cell.HARMFUL, leaving.cell(ABOVE.up(2)));
	}

	@Test
	void aPlayerOnAFullBlockThatHurtsStandsThereButOthersDoNot() {
		for (int x = 0; x <= 1; x++) grid.set(x, 0, 0, Cell.HARMFUL);
		Grid standing = grid.standingOn(IN, 1);
		assertTrue(standing.standable(ABOVE));
		assertFalse(standing.standable(new Pos(1, 1, 0)), "on the block beside it");
	}

	@Test
	void aPlayerHeldUpByABlockWithAFireOnItStandsInTheFire() {
		grid.set(0, 0, 0, Cell.SOLID).set(0, 1, 0, Cell.HARMFUL);
		assertTrue(grid.standingOn(IN, 1).standable(ABOVE));
	}

	@Test
	void whatHurtsAndIsNoFullBlockIsNoFloor() {
		grid.set(0, 0, 0, Cell.HARMFUL);
		assertFalse(grid.standingOn(IN, 0.4375).standable(ABOVE), "on a campfire");
		assertFalse(grid.standingOn(null, 1).standable(ABOVE), "held up by nothing, such as above lava");
	}

	@Test
	void aPlayerStandsInADoorway() {
		grid.set(0, 0, 0, Cell.SOLID).door(0, 1, 0, 1, 0);
		assertTrue(grid.standable(ABOVE));
		assertFalse(grid.set(0, 2, 0, Cell.SOLID).standable(ABOVE), "with no room for the head");
	}

	@Test
	void aDoorwayIsNoPlaceForWhoLeadsAroundDoors() {
		grid.set(0, 0, 0, Cell.SOLID).door(0, 1, 0, 1, 0).set(1, 0, 0, Cell.SOLID);
		Grid without = grid.withoutDoorways();
		assertEquals(Cell.AVOID, without.cell(ABOVE));
		assertFalse(without.standable(ABOVE));
		assertTrue(without.standable(new Pos(1, 1, 0)), "beside it");
	}

	@Test
	void feetOnTheLowerHalfOfStairsBelongToThePlaceAboveThem() {
		grid.set(0, 0, 0, Cell.stairs(1, 0));
		assertEquals(ABOVE, grid.nearestPlace(IN));
	}

	@Test
	void feetHeldUpBesideAPartialBlockBelongToIt() {
		grid.set(0, 0, 0, Cell.floor(0.5));
		assertEquals(IN, grid.nearestPlace(ABOVE));
		grid.set(0, 0, 0, Cell.floor(0.125));
		assertEquals(ABOVE, grid.nearestPlace(ABOVE), "too far down for a step");
	}

	@Test
	void aFloorMoreThanAStepBelowTheFeetDoesNotHoldThem() {
		grid.set(0, 0, 0, Cell.SOLID);
		assertTrue(grid.holds(ABOVE, 1.5));
		assertFalse(grid.holds(ABOVE, 1.9375), "on the edge of a dirt path beside it");
		assertFalse(grid.holds(IN, 1), "no place to stand at all");
	}

	@Test
	void theWalkStartsOnTheBlockWhoseEdgeHoldsThePlayerUp() {
		Pos east = new Pos(1, 0, 0);
		grid.set(0, 0, 0, Cell.floor(0.5)).set(1, 0, 0, Cell.SOLID);
		assertEquals(east.up(1), grid.start(ABOVE, 1, east), "above a slab, held up by the block beside it");
		assertEquals(IN, grid.start(IN, 0.5, IN), "on the slab");
		assertEquals(IN, grid.start(ABOVE, 1, null), "in the air");
		grid.set(0, 0, 0, Cell.OPEN);
		assertEquals(east.up(1), grid.start(ABOVE, 1, east), "above no floor at all");
		grid.set(0, 0, 0, Cell.floor(0.9375));
		assertEquals(IN, grid.start(ABOVE, 1, east), "above a dirt path, hardly lower than the block beside it");
	}

	@Test
	void theWalkStartsWhereThePlayerIsWhenItCannotStandOnWhatHoldsItUp() {
		grid.set(0, 0, 0, Cell.SOLID).set(1, 1, 0, Cell.AVOID);
		assertEquals(ABOVE, grid.start(ABOVE, 1.5, new Pos(1, 1, 0)));
	}

	@Test
	void pushedAgainstAFenceTheWalkStartsBesideIt() {
		TestGrid level = TestGrid.flat(-2, 2, 0);
		assertEquals(ABOVE, level.startBeside(ABOVE, 0.9, 0.5), "in a place to stand, also at its edge");
		level.set(0, 1, 0, Cell.AVOID);
		assertEquals(ABOVE.offset(1, 0, 0), level.startBeside(ABOVE, 0.925, 0.5), "the middle of the body is in the block of the fence");
		assertEquals(ABOVE.offset(0, 0, -1), level.startBeside(ABOVE, 0.5, 0.05));
		assertEquals(ABOVE.offset(0, 0, -1), level.startBeside(ABOVE, 0.75, 0.1), "nearer to that block than to the one in the east");
		assertEquals(ABOVE.offset(1, 0, 0), level.set(0, 1, -1, Cell.AVOID).startBeside(ABOVE, 0.75, 0.1), "where one can stand");
		assertEquals(ABOVE, level.startBeside(ABOVE, 0.5, 0.5), "on top of it, beside no place that the body is in");
	}

	@Test
	void inACornerOfTheFenceTheWalkStartsInTheBlockAcross() {
		TestGrid level = TestGrid.flat(-2, 2, 0);
		for (int i = -2; i <= 0; i++) level.set(i, 1, 0, Cell.AVOID).set(0, 1, i, Cell.AVOID);
		assertEquals(ABOVE.offset(-1, 0, -1), level.startBeside(ABOVE, 0.075, 0.075));
		assertEquals(ABOVE, level.startBeside(ABOVE, 0.4, 0.075), "the body is not in that one");
	}

	@Test
	void besideAFenceTheWalkCanStartOnALowerFloor() {
		TestGrid level = TestGrid.flat(-2, 2, 0).set(0, 1, 0, Cell.AVOID).set(1, 0, 0, Cell.floor(0.9375));
		assertEquals(new Pos(1, 0, 0), level.startBeside(ABOVE, 0.925, 0.5), "on a dirt path");
	}

	@Test
	void besideAFloorTheWalkStartsWhereThePlayerSwimsOrHangs() {
		TestGrid level = TestGrid.flat(-2, 2, 0).set(0, 0, 0, Cell.OPEN);
		assertEquals(ABOVE, level.set(0, 1, 0, Cell.WATER).startBeside(ABOVE, 0.75, 0.5), "in water");
		assertEquals(ABOVE, level.set(0, 1, 0, Cell.climbable(0, 1)).startBeside(ABOVE, 0.75, 0.5), "on a ladder");
	}

	@Test
	void inWaterTheWalkStartsWhereThePlayerSwims() {
		grid.set(0, 0, 0, Cell.WATER).set(0, -1, 0, Cell.floor(0.875)).set(1, 0, 0, Cell.SOLID);
		assertEquals(IN, grid.start(IN, 0, new Pos(0, -1, 0)), "on the bottom");
		assertEquals(IN, grid.start(ABOVE, 1.1, null), "leaping out of it");
		assertEquals(new Pos(1, 1, 0), grid.start(ABOVE, 1, new Pos(1, 0, 0)), "on the edge of the shore");
	}

	@Test
	void onALadderTheWalkStartsWhereThePlayerHangs() {
		Pos high = new Pos(0, 2, 0);
		grid.set(0, 0, 0, Cell.SOLID).set(1, 1, 0, Cell.SOLID);
		for (int y = 1; y <= 2; y++) grid.set(0, y, 0, Cell.climbable(0, 1));
		assertTrue(grid.hangs(high));
		assertEquals(high, grid.start(high, 2.4, null));
		assertEquals(new Pos(1, 2, 0), grid.start(high, 2, new Pos(1, 1, 0)), "held up by the block beside it");
		assertFalse(grid.hangs(ABOVE), "at its foot there is a floor");
		grid.set(0, 3, 0, Cell.SOLID);
		assertFalse(grid.hangs(high), "no room for the head");
	}

	@Test
	void onTheUpperEdgeOfALadderTheWalkStartsOnItsHighestRung() {
		Pos rung = new Pos(0, 2, 0);
		Pos above = rung.up(1);
		grid.set(0, 0, 0, Cell.SOLID);
		for (int y = 1; y <= 2; y++) grid.set(0, y, 0, Cell.climbable(0, 1));
		assertEquals(rung, grid.start(above, 3, rung));
		grid.set(0, 2, 0, Cell.AVOID);
		assertEquals(above, grid.start(above, 3, rung), "on something that is neither climbed nor stood on");
	}

	@Test
	void aBlockHoldsUpAPlayerAboveItOrInsideAPartialOne() {
		grid.set(0, 0, 0, Cell.SOLID);
		assertEquals(ABOVE, grid.placeOn(IN));
		grid.set(0, 0, 0, Cell.stairs(1, 0));
		assertEquals(ABOVE, grid.placeOn(IN), "stairs");
		grid.set(0, 0, 0, Cell.floor(0.5));
		assertEquals(IN, grid.placeOn(IN));
	}

	@Test
	void aGoalIsHalfABlockOffToo() {
		grid.set(0, 0, 0, Cell.floor(0.5));
		assertEquals(Goal.at(IN), grid.nearestPlace(Goal.at(ABOVE)));
		assertEquals(new Goal(0, null, 0), grid.nearestPlace(new Goal(0, null, 0)), "at any height");
	}

	@Test
	void onTheWayIntoWaterItsSurfaceIsRoomAndTheRestHoldsThePlayerUp() {
		TestGrid pool = TestGrid.flat(-1, 1, 0).set(0, 0, 0, Cell.WATER).set(0, -1, 0, Cell.WATER);
		Grid into = pool.intoWater();
		assertEquals(Cell.OPEN, into.cell(0, 0, 0));
		assertEquals(Cell.SOLID, into.cell(0, -1, 0));
		assertEquals(Cell.SOLID, into.cell(1, 0, 0), "the same as ever");
		assertTrue(into.standable(new Pos(0, 0, 0)));
	}

	@Test
	void whoeverWantsToGetBackGoesNoFurtherDownThanUp() {
		TestGrid stairs = new TestGrid(0, 4).column(0, 0, 0, 5).column(1, 0, 0, 4).column(2, 0, 0, 2);
		Grid back = stairs.andBack();
		Pos top = new Pos(0, 5, 0);
		Pos step = new Pos(1, 4, 0);
		Pos below = new Pos(2, 2, 0);
		assertEquals(Cell.SOLID, back.cell(1, 3, 0));
		assertTrue(back.steps(top).leadTo(step), "one block");
		assertFalse(back.steps(step).leadTo(below), "two blocks");
		assertFalse(back.remembered().steps(step).leadTo(below));
		assertTrue(stairs.steps(step).leadTo(below), "without a thought of the way back");
	}

	@Test
	void whoeverWantsToGetBackLeavesTheWaterWhereTheyCan() {
		TestGrid pool = new TestGrid(0, 4).column(0, 0, 0, 4).set(1, 0, 0, Cell.SOLID).set(1, 1, 0, Cell.WATER).set(1, 2, 0, Cell.WATER).set(1, 3, 0, Cell.WATER);
		assertTrue(pool.andBack().steps(new Pos(1, 3, 0)).leadTo(new Pos(0, 4, 0)));
	}

	@Test
	void aPlaceBurnsWhereItsFloorIsHot() {
		TestGrid world = TestGrid.flat(0, 2, 0).set(1, 0, 0, Cell.HOT);
		assertTrue(world.burns(new Pos(1, 1, 0)));
		assertFalse(world.burns(new Pos(0, 1, 0)), "beside it");
		assertFalse(world.burns(new Pos(1, 2, 0)), "above it");
		assertFalse(world.set(1, 1, 0, Cell.floor(0.5)).burns(new Pos(1, 1, 0)), "with a slab on it");
	}
}
