package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WalkerTest {
	private static final Pos START = new Pos(0, 1, 0);

	private final TestGrid flat = TestGrid.flat(-5, 12, 0);

	@Test
	void facesTheCenterOfTheNextStep() {
		assertEquals(-90f, yawToward(new Pos(1, 1, 0)), 1e-3, "east");
		assertEquals(0f, yawToward(new Pos(0, 1, 1)), 1e-3, "south");
		assertEquals(90f, yawToward(new Pos(-1, 1, 0)), 1e-3, "west");
		assertEquals(180f, Math.abs(yawToward(new Pos(0, 1, -1))), 1e-3, "north");
	}

	@Test
	void movesOnWhenStandingInTheStep() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0), new Pos(1, 1, 1)), false);
		assertEquals(Walker.State.WALKING, w.tick(still(START, 0.5, 0.5)).state());
		Walker.Move m = w.tick(still(new Pos(1, 1, 0), 1.5, 0.5));
		assertEquals(Walker.State.WALKING, m.state());
		assertEquals(Keys.FORWARD, m.keys());
		assertEquals(0f, m.yaw(), 1e-3, "now heading south to the second step");
		assertEquals(Walker.State.ARRIVED, w.tick(still(new Pos(1, 1, 1), 1.5, 1.5)).state());
	}

	@Test
	void theWayLeadsFromTheStepReachedLastToTheGoal() {
		TestGrid g = TestGrid.flat(0, 5, 0).set(2, 1, 0, Cell.floor(0.5));
		Walker w = new Walker(g, START, List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0), new Pos(4, 1, 0)), false);
		Way.Spot goal = new Way.Spot(4.5, 1, 0.5);
		assertEquals(new Way(List.of(new Way.Spot(0.5, 1, 0.5), new Way.Spot(1.5, 1, 0.5), new Way.Spot(2.5, 1.5, 0.5),
			new Way.Spot(3.5, 1, 0.5), goal), goal, 0, 4), w.way());
		w.tick(still(new Pos(1, 1, 0), 1.5, 0.5));
		assertEquals(new Way(List.of(new Way.Spot(1.5, 1, 0.5), new Way.Spot(2.5, 1.5, 0.5), new Way.Spot(3.5, 1, 0.5), goal), goal, 1, 4), w.way());
	}

	@Test
	void theWayStaysWhereAFloorHasGone() {
		TestGrid g = TestGrid.flat(0, 2, 0);
		Walker w = new Walker(g, START, List.of(new Pos(1, 1, 0)), false);
		g.set(1, 0, 0, Cell.OPEN);
		assertEquals(new Way.Spot(1.5, 1, 0.5), w.way().goal());
	}

	@Test
	void aStepIsNotReachedInTheAir() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(0, 1, 0, Cell.SOLID);
		Walker w = new Walker(g, new Pos(0, 2, 0), List.of(new Pos(1, 1, 0)), false);
		assertEquals(Walker.State.WALKING, w.tick(motion(new Pos(1, 1, 0), 1.5, 0.5, 0, 0, false, false)).state());
		assertEquals(Walker.State.ARRIVED, w.tick(still(new Pos(1, 1, 0), 1.5, 0.5)).state());
	}

	@Test
	void aRouteNeedsAStep() {
		assertThrows(IllegalArgumentException.class, () -> new Walker(flat, START, List.of(), false));
	}

	@Test
	void jumpsOnlyWhenBlockedOnTheGroundBeforeAHigherStep() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(1, 1, 0, Cell.SOLID);
		Walker up = new Walker(g, START, List.of(new Pos(1, 2, 0)), false);
		assertFalse(up.tick(motion(START, 0.6, 0.5, 0, 0, true, false)).jump(), "not blocked yet");
		assertTrue(up.tick(motion(START, 0.7, 0.5, 0, 0, true, true)).jump());
		assertFalse(up.tick(motion(START, 0.7, 0.5, 0, 0, false, true)).jump(), "already in the air");
		assertFalse(up.tick(new Motion(0.7, 1.5, 0.5, 0, 0, 0, true, true, 0.098, 0.546)).jump(), "high enough to step up the rest");
		Walker level = new Walker(flat, START, List.of(new Pos(1, 1, 0)), false);
		assertFalse(level.tick(motion(START, 0.7, 0.5, 0, 0, true, true)).jump(), "blocked on flat ground is no reason to jump");
	}

	@Test
	void keepsTheFacingRightAboveTheStep() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(0, 1, 0, Cell.SOLID);
		Walker w = new Walker(g, new Pos(0, 2, 0), List.of(new Pos(1, 1, 0)), false);
		assertTrue(Float.isNaN(w.tick(motion(new Pos(1, 2, 0), 1.5, 0.5, 0, 0, false, false)).yaw()));
	}

	@Test
	void brakesBeforeFallingPastTheLanding() {
		TestGrid g = TestGrid.flat(0, 2, 0).column(0, 1, 0, 3);
		Walker w = new Walker(g, new Pos(0, 4, 0), List.of(new Pos(1, 1, 0)), false);
		Walker.Move m = w.tick(motion(new Pos(1, 3, 0), 1.35, 0.5, 0.12, 0, false, false));
		assertEquals(Keys.BACK, m.keys());
		assertEquals(-90f, m.yaw(), 1e-3, "facing the way it moves, so back slows it down");
	}

	@Test
	void slidesSlowlyOffALedgeBeforeADrop() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(0, 1, 0, Cell.SOLID);
		Walker w = new Walker(g, new Pos(0, 2, 0), List.of(new Pos(1, 1, 0)), false);
		assertEquals(Keys.FORWARD, w.tick(motion(new Pos(0, 2, 0), 0.9, 0.5, 0.118, 0, true, false)).keys(), "not at the edge yet");
		assertEquals(Keys.NONE, w.tick(motion(new Pos(1, 2, 0), 1.1, 0.5, 0.118, 0, true, false)).keys(), "0.26 blocks of slide are enough");
		assertEquals(Keys.FORWARD, w.tick(still(new Pos(1, 2, 0), 1.2, 0.5)).keys(), "stopped on the ledge");
		assertEquals(Keys.FORWARD, w.tick(still(new Pos(1, 2, 0), 1.7, 0.5)).keys(), "held up by something behind the landing");
	}

	@Test
	void isStuckWhenAStepTakesTooLong() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0)), false);
		for (int i = 0; i < Walker.STEP_TICKS; i++) assertEquals(Walker.State.WALKING, w.tick(still(START, 0.5, 0.5)).state());
		assertEquals(Walker.State.STUCK, w.tick(still(START, 0.5, 0.5)).state());
	}

	/** It takes 63 ticks from there. */
	@Test
	void whoFallsDeepIsNotStuck() {
		TestGrid g = TestGrid.flat(0, 2, 0).withoutFallDamage().column(0, 1, 0, 99);
		Walker w = new Walker(g, new Pos(0, 100, 0), List.of(new Pos(1, 1, 0)), false);
		for (int i = 0; i < 2 * Walker.STEP_TICKS; i++) assertEquals(Walker.State.WALKING, w.tick(motion(new Pos(1, 100 - i / 2, 0), 1.5, 0.5, 0, 0, false, false)).state());
		assertEquals(Walker.State.ARRIVED, w.tick(still(new Pos(1, 1, 0), 1.5, 0.5)).state());
		assertEquals(Walker.maxTicks(1) + Body.fallTicks(99), w.maxTicks());
	}

	@Test
	void eachStepGetsItsOwnTimeAndTheWalkEndsWithinMaxTicks() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0), new Pos(2, 1, 0)), false);
		int ticks = 0;
		for (; ticks < Walker.STEP_TICKS; ticks++) w.tick(still(START, 0.5, 0.5));
		Walker.State s;
		do {
			s = w.tick(motion(new Pos(1, 1, 0), 1.5, 0.5, 1, 0, true, false)).state();
			ticks++;
		} while (s == Walker.State.WALKING);
		assertEquals(Walker.State.STUCK, s);
		assertEquals(w.maxTicks(), ticks, "the slowest walk that never comes to rest ends exactly at maxTicks");
	}

	@Test
	void endsWhenMovedOffTheRoute() {
		for (Pos feet : List.of(new Pos(0, 1, 1), new Pos(2, 1, 0), new Pos(0, 0, 0), new Pos(0, 2, 0))) {
			Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0)), true);
			assertEquals(Walker.State.OFF_ROUTE, w.tick(still(feet, feet.x() + 0.5, feet.z() + 0.5)).state(), "at " + feet);
		}
	}

	@Test
	void goesOnWhileItBouncesAboveTheRoute() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0)), false);
		assertEquals(Walker.State.WALKING, w.tick(motion(new Pos(0, 3, 0), 0.5, 0.5, 0, 0, false, false)).state());
		assertEquals(Walker.State.WALKING, w.tick(still(START, 0.5, 0.5)).state(), "nor does it give up once it has landed");
	}

	@Test
	void goesOnWhenABounceCarriesItOntoTheStepAfterTheNext() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(2, 1, 0, Cell.SOLID);
		List<Pos> steps = List.of(new Pos(1, 1, 0), new Pos(2, 2, 0));
		Pos above = new Pos(1, 2, 0);
		Walker.Move m = new Walker(g, START, steps, false).tick(still(above, 1.8, 0.5));
		assertEquals(Walker.State.WALKING, m.state(), "on the edge of the higher step");
		assertEquals(-90f, m.yaw(), 1e-3, "toward it");
		assertEquals(Walker.State.OFF_ROUTE, new Walker(g, START, steps, false).tick(still(above, 1.6, 0.5)).state(), "on something else");
	}

	@Test
	void brakesBeforeAnsweringThatItWasMovedOffTheRoute() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0)), true);
		Walker.Move m = w.tick(motion(new Pos(0, 1, 1), 0.5, 1.5, 0, 0.3, true, false));
		assertEquals(Walker.State.WALKING, m.state());
		assertEquals(Keys.BACK, m.keys());
		assertEquals(0f, m.yaw(), 1e-3, "facing south, the way it slides");
		assertEquals(Walker.State.OFF_ROUTE, w.tick(still(START, 0.5, 0.5)).state(), "back on the route is too late");
	}

	@Test
	void endsWhenTheNextStepCanNoLongerBeMade() {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		Walker w = new Walker(g, START, List.of(new Pos(1, 1, 0)), false);
		assertEquals(Walker.State.WALKING, w.tick(still(START, 0.5, 0.5)).state());
		g.set(1, 0, 0, Cell.OPEN);
		assertEquals(Walker.State.WAY_CHANGED, w.tick(still(START, 0.5, 0.5)).state());
	}

	@Test
	void endsWhenThereIsNoLongerRoomToJumpOntoTheNextStep() {
		TestGrid g = TestGrid.flat(-5, 5, 0).set(1, 1, 0, Cell.SOLID);
		Walker w = new Walker(g, START, List.of(new Pos(1, 2, 0)), false);
		assertEquals(Walker.State.WALKING, w.tick(still(START, 0.5, 0.5)).state());
		g.set(0, 3, 0, Cell.SOLID);
		assertEquals(Walker.State.WAY_CHANGED, w.tick(still(START, 0.5, 0.5)).state());
	}

	@Test
	void endsWhenTheStepIsGoneAlthoughTheBlockBehindHoldsThePlayerUp() {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		Walker w = new Walker(g, START, List.of(new Pos(1, 1, 0)), false);
		g.set(1, 0, 0, Cell.OPEN);
		assertEquals(Walker.State.WAY_CHANGED, w.tick(still(new Pos(1, 1, 0), 1.1, 0.5)).state());
	}

	@Test
	void theBlockBehindMayGoOnceThePlayerIsInTheStep() {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		Walker w = new Walker(g, START, List.of(new Pos(1, 1, 0)), false);
		g.set(0, 0, 0, Cell.OPEN);
		assertEquals(Walker.State.WALKING, w.tick(still(new Pos(1, 1, 0), 1.1, 0.5)).state());
	}

	@Test
	void walksOnOutOfAFireThatComesToWhereItIs() {
		Pos first = new Pos(1, 1, 0);
		TestGrid g = TestGrid.flat(-5, 5, 0);
		Walker w = new Walker(g, START, List.of(first, new Pos(2, 1, 0)), false);
		g.set(0, 1, 0, Cell.HARMFUL);
		assertEquals(Walker.State.WALKING, w.tick(still(START, 0.5, 0.5)).state(), "at the start");
		g.set(1, 1, 0, Cell.HARMFUL);
		assertEquals(Walker.State.WALKING, w.tick(still(first, 1.5, 0.5)).state(), "in the next step");
	}

	@Test
	void sneaksWhereTheFloorBurns() {
		Pos hot = new Pos(1, 1, 0);
		Walker w = new Walker(TestGrid.flat(-5, 5, 0).set(1, 0, 0, Cell.HOT), START, List.of(hot, new Pos(2, 1, 0)), false);
		assertFalse(w.tick(still(START, 0.5, 0.5)).sneak(), "before it");
		Walker.Move onto = w.tick(still(START, 0.8, 0.5));
		assertTrue(onto.sneak(), "as soon as a side is over it");
		assertEquals(Keys.FORWARD, onto.keys());
		assertFalse(onto.sprint());
		assertTrue(w.tick(still(hot, 1.5, 0.5)).sneak());
		assertFalse(w.tick(still(new Pos(2, 1, 0), 2.5, 0.5)).sneak(), "past it");
	}

	@Test
	void sneaksOnAHotFloorAlsoWhileItStops() {
		Walker w = new Walker(TestGrid.flat(-5, 5, 0).set(0, 0, 0, Cell.HOT).set(1, 1, 0, Cell.HARMFUL), START, List.of(new Pos(1, 1, 0)), false);
		Walker.Move move = w.tick(motion(START, 0.5, 0.5, 0.1, 0, true, false));
		assertEquals(Keys.BACK, move.keys());
		assertTrue(move.sneak());
	}

	/** Vanilla holds back at the edge who sneaks, but not where the step is so low that they walk down. */
	@Test
	void letsGoOfSneakAtTheEdgeOfAHotFloor() {
		TestGrid g = TestGrid.flat(-5, 5, 0).set(0, 1, 0, Cell.HOT);
		Pos up = START.up(1);
		Walker w = new Walker(g, up, List.of(new Pos(1, 1, 0)), false);
		assertTrue(w.tick(still(up, 1.1, 0.5)).sneak());
		Walker.Move off = w.tick(still(up, 1.25, 0.5));
		assertFalse(off.sneak());
		assertEquals(Keys.FORWARD, off.keys());
		g.set(1, 1, 0, Cell.floor(0.5));
		assertTrue(new Walker(g, up, List.of(new Pos(1, 1, 0)), false).tick(still(up, 1.25, 0.5)).sneak(), "half a block down");
	}

	@Test
	void endsWhenAFireComesToTheNextStep() {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		Walker w = new Walker(g, START, List.of(new Pos(1, 1, 0)), false);
		g.set(1, 1, 0, Cell.HARMFUL);
		assertEquals(Walker.State.WAY_CHANGED, w.tick(still(START, 0.5, 0.5)).state());
	}

	@Test
	void endsAsSoonAsDragonsBreathComesAnywhereOntoTheWay() {
		for (int x = 1; x <= 3; x++) {
			TestGrid g = TestGrid.flat(-5, 5, 0);
			Walker w = new Walker(g, START, List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0)), false);
			assertEquals(Walker.State.WALKING, w.tick(still(START, 0.5, 0.5)).state());
			g.breathing(new Pos(x, 1, 0));
			assertEquals(Walker.State.IN_BREATH, w.tick(still(START, 0.5, 0.5)).state(), "at x=" + x);
		}
	}

	@Test
	void walksOnOutOfDragonsBreathThatComesToWhereItIs() {
		Pos first = new Pos(1, 1, 0);
		TestGrid g = TestGrid.flat(-5, 5, 0);
		Walker w = new Walker(g, START, List.of(first, new Pos(2, 1, 0)), false);
		g.breathing(START, first);
		assertEquals(Walker.State.WALKING, w.tick(still(START, 0.5, 0.5)).state(), "at the start");
		assertEquals(Walker.State.WALKING, w.tick(still(first, 1.5, 0.5)).state(), "in the next step");
	}

	@Test
	void brakesInTheGoalBeforeItsBodySlidesOut() {
		Pos goal = new Pos(1, 1, 0);
		double halfAPush = Body.push(true, Body.MOVEMENT_SPEED, Body.FRICTION) / 2;
		Walker w = new Walker(flat, START, List.of(goal), false);
		Walker.Move faster = w.tick(motion(goal, 1.65, 0.5, halfAPush + 0.001, 0, true, false));
		assertEquals(Keys.BACK, faster.keys());
		assertEquals(-90f, faster.yaw(), 1e-3, "facing the way it slides");
		Walker.Move slower = w.tick(motion(goal, 1.65, 0.5, halfAPush - 0.001, 0, true, false));
		assertEquals(90f, slower.yaw(), 1e-3, "back would push it the other way, so it walks to the middle");
		Walker.Move stays = w.tick(motion(goal, 1.5, 0.5, halfAPush + 0.001, 0, true, false));
		assertEquals(Keys.NONE, stays.keys(), "it comes to rest inside by itself");
		assertEquals(Walker.State.WALKING, stays.state(), "but has not yet");
	}

	@Test
	void brakesOnTheWayToWhereItMustNotSlidePast() {
		Pos next = new Pos(1, 1, 0);
		Pos below = new Pos(1, 0, 0);
		Motion fast = onIce(0.5, 0.2);
		assertEquals(Keys.BACK, new Walker(flat, START, List.of(next), false).tick(fast).keys(), "the goal");
		assertEquals(Keys.BACK, new Walker(flat, START, List.of(next, new Pos(1, 1, 1)), false).tick(fast).keys(), "a turn");
		TestGrid drop = TestGrid.flat(-5, 5, -1);
		drop.set(0, 0, 0, Cell.SOLID);
		assertEquals(Keys.BACK, new Walker(drop, START, List.of(below, new Pos(2, 0, 0)), false).tick(fast).keys(), "a landing");
		assertEquals(Keys.FORWARD, new Walker(flat, START, List.of(next, new Pos(2, 1, 0)), false).tick(fast).keys(), "straight on");
		assertEquals(Keys.FORWARD, new Walker(flat, START, List.of(next), false).tick(onIce(0.5, 0.1)).keys(), "slow enough");
	}

	@Test
	void brakesInAJumpOnlyOnceItIsOverTheBlock() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(1, 1, 0, Cell.SOLID);
		Walker w = new Walker(g, START, List.of(new Pos(1, 2, 0)), false);
		assertEquals(Keys.FORWARD, w.tick(motion(new Pos(0, 2, 0), 0.9, 0.5, 0.15, 0, false, false)).keys());
		assertEquals(Keys.BACK, w.tick(motion(new Pos(1, 2, 0), 1.1, 0.5, 0.15, 0, false, false)).keys());
	}

	@Test
	void brakesInTheAirOnTheWayDown() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(0, 1, 0, Cell.floor(0.5));
		Walker w = new Walker(g, START, List.of(new Pos(1, 1, 0)), false);
		assertEquals(Keys.BACK, w.tick(motion(START, 0.95, 0.5, 0.15, 0, false, false)).keys());
	}

	@Test
	void arrivesOnlyIfItsBodyStaysInTheGoal() {
		Pos goal = new Pos(1, 1, 0);
		Walker w = new Walker(flat, START, List.of(goal), false);
		assertEquals(Walker.State.WALKING, w.tick(still(goal, 1.2, 0.5)).state(), "still over the block behind");
		assertEquals(Walker.State.WALKING, w.tick(motion(goal, 1.28, 0.5, 0.02, 0, true, false)).state(), "about to slide in");
		assertEquals(Walker.State.WALKING, w.tick(motion(goal, 1.65, 0.5, 0.04, 0, true, false)).state(), "slides out of it");
		assertEquals(Walker.State.ARRIVED, w.tick(still(goal, 1.65, 0.5)).state());
	}

	@Test
	void landsBeforeAnsweringThatItWasMovedOffTheRoute() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0)), true);
		Pos off = new Pos(0, 1, 1);
		assertEquals(Walker.State.WALKING, w.tick(motion(off, 0.5, 1.5, 0, 0, false, false)).state());
		assertEquals(Walker.State.OFF_ROUTE, w.tick(still(off, 0.5, 1.5)).state());
	}

	@Test
	void brakesBeforeSlidingOffTheSideOfTheRoute() {
		Walker.Move south = new Walker(flat, START, List.of(new Pos(1, 1, 0)), false).tick(motion(START, 0.5, 0.6, 0, 0.1, true, false));
		assertEquals(Keys.BACK, south.keys(), "going east, sliding south");
		assertEquals(0f, south.yaw(), 1e-3, "facing south");
		Walker.Move east = new Walker(flat, START, List.of(new Pos(0, 1, 1)), false).tick(motion(START, 0.6, 0.5, 0.1, 0, true, false));
		assertEquals(Keys.BACK, east.keys(), "going south, sliding east");
		assertEquals(-90f, east.yaw(), 1e-3, "facing east");
	}

	@Test
	void goesToTheMiddleFirstWhenItStartsAtTheSideOfItsBlock() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0)), false);
		assertEquals(0f, w.tick(still(START, 0.5, 0.1)).yaw(), 1e-3, "south, to the middle");
		assertEquals(-90f, w.tick(still(START, 0.5, 0.5)).yaw(), 1e-3, "east, to the next step");
	}

	@Test
	void theStartIsAStepWhenItIsTheGoalOrThePlayerIsBesideItAndTheRoute() {
		Pos west = new Pos(-1, 1, 0);
		Pos besideIt = new Pos(1, 1, 0);
		assertEquals(List.of(west), Walker.stepsFrom(START, START, List.of(west)), "on the start");
		assertEquals(List.of(START, west), Walker.stepsFrom(besideIt, START, List.of(west)));
		assertEquals(List.of(START), Walker.stepsFrom(besideIt, START, List.of()), "the start is the goal");
		assertEquals(List.of(START), Walker.stepsFrom(START, START, List.of()), "the same, on the start");
		Pos below = new Pos(1, -1, 0);
		assertEquals(List.of(below), Walker.stepsFrom(besideIt, START, List.of(below)), "the route leads down right there");
	}

	@Test
	void goesOntoTheStartFirstWhenItsEdgeHoldsThePlayerUp() {
		Walker w = new Walker(ledge(), START, List.of(START, new Pos(0, 1, 1)), false);
		Walker.Move back = w.tick(still(new Pos(1, 1, 0), 1.2, 0.5));
		assertEquals(Keys.FORWARD, back.keys());
		assertEquals(90f, back.yaw(), 1e-3, "west, to the middle of the start");
		assertEquals(0f, w.tick(still(START, 0.5, 0.5)).yaw(), 1e-3, "south, to the next step");
	}

	@Test
	void theStartCanBeTheGoal() {
		Walker w = new Walker(ledge(), START, List.of(START), false);
		assertEquals(Walker.State.WALKING, w.tick(still(new Pos(1, 1, 0), 1.2, 0.5)).state(), "beside it");
		assertEquals(Walker.State.WALKING, w.tick(still(START, 0.9, 0.5)).state(), "in it, but not with the whole body");
		assertEquals(Walker.State.ARRIVED, w.tick(still(START, 0.6, 0.5)).state());
	}

	@Test
	void endsWhenTheStartNoLongerHoldsThePlayerUp() {
		Walker w = new Walker(ledge(), START, List.of(START), false);
		assertEquals(Walker.State.OFF_ROUTE, w.tick(still(new Pos(1, 1, 0), 1.4, 0.5)).state());
	}

	@Test
	void turnsOnlyWhenItsBodyIsInsideTheBlock() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0), new Pos(1, 1, 1)), false);
		assertEquals(-90f, w.tick(still(new Pos(1, 1, 0), 1.1, 0.5)).yaw(), 1e-3, "still going east");
		assertEquals(0f, w.tick(still(new Pos(1, 1, 0), 1.5, 0.5)).yaw(), 1e-3, "now south");
	}

	@Test
	void stepsUpWithoutAJump() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(1, 1, 0, Cell.stairs(-1, 0));
		Walker w = new Walker(g, START, List.of(new Pos(1, 2, 0)), false);
		assertFalse(w.tick(motion(START, 0.7, 0.5, 0, 0, true, true)).jump());
	}

	@Test
	void walksDownAStepWithoutLandingFirstWhenTheRouteGoesStraightOn() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(0, 1, 1, Cell.floor(0.5));
		Pos start = new Pos(0, 1, 1);
		Pos down = new Pos(1, 1, 1);
		Motion half = new Motion(1.1, 1.5, 1.5, 0.118, 0, 0, true, false, 0.098, 0.546);
		assertEquals(Keys.FORWARD, new Walker(g, start, List.of(down, new Pos(2, 1, 1)), false).tick(half).keys(), "straight on");
		assertEquals(Keys.NONE, new Walker(g, start, List.of(down, new Pos(1, 1, 2)), false).tick(half).keys(), "a turn");
		assertEquals(Keys.NONE, new Walker(g, start, List.of(down), false).tick(half).keys(), "the goal");
	}

	@Test
	void arrivesOnlyWithItsFeetOnTheFloorOfTheGoal() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(1, 0, 0, Cell.floor(0.9375));
		Walker w = new Walker(g, START, List.of(new Pos(1, 0, 0)), false);
		assertEquals(Walker.State.WALKING, w.tick(still(new Pos(1, 1, 0), 1.1, 0.5)).state(), "held up by the block before");
		assertEquals(Walker.State.ARRIVED, w.tick(new Motion(1.5, 0.9375, 0.5, 0, 0, 0, true, false, 0.098, 0.546)).state());
	}

	/** Flat ground that ends right to the east of the start. */
	private static TestGrid ledge() {
		TestGrid g = new TestGrid(-5, 5);
		for (int z = -5; z <= 5; z++) g.set(0, 0, z, Cell.SOLID);
		return g;
	}

	private float yawToward(Pos step) {
		return new Walker(flat, START, List.of(step), false).tick(still(START, 0.5, 0.5)).yaw();
	}

	/** On the start, going east on blue ice, where the player slides on for ten times its speed. */
	private static Motion onIce(double x, double vx) {
		double friction = 0.989;
		return new Motion(x, 1, 0.5, vx, 0, 0, true, false, Body.push(true, Body.MOVEMENT_SPEED, friction), Body.keep(true, friction));
	}

	private static Motion still(Pos feet, double x, double z) {
		return motion(feet, x, z, 0, 0, true, false);
	}

	/** On ordinary ground, or in the air. */
	private static Motion motion(Pos feet, double x, double z, double vx, double vz, boolean onGround, boolean blocked) {
		return new Motion(x, feet.y(), z, vx, 0, vz, onGround, blocked, Body.push(onGround, Body.MOVEMENT_SPEED, Body.FRICTION),
			Body.keep(onGround, Body.FRICTION));
	}
}
