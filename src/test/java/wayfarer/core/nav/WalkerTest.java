package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WalkerTest {
	private static final Pos START = new Pos(0, 1, 0);
	private static final int[][] DIRECTIONS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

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
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0), new Pos(1, 1, 1)));
		assertEquals(Walker.State.WALKING, w.tick(still(START, 0.5, 0.5)).state());
		Walker.Move m = w.tick(still(new Pos(1, 1, 0), 1.5, 0.5));
		assertEquals(Walker.State.WALKING, m.state());
		assertEquals(Walker.Keys.FORWARD, m.keys());
		assertEquals(0f, m.yaw(), 1e-3, "now heading south to the second step");
		assertEquals(Walker.State.ARRIVED, w.tick(still(new Pos(1, 1, 1), 1.5, 1.1)).state());
	}

	@Test
	void aStepIsNotReachedInTheAir() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(0, 1, 0, Cell.SOLID);
		Walker w = new Walker(g, new Pos(0, 2, 0), List.of(new Pos(1, 1, 0)));
		assertEquals(Walker.State.WALKING, w.tick(motion(new Pos(1, 1, 0), 1.5, 0.5, 0, 0, false, false)).state());
		assertEquals(Walker.State.ARRIVED, w.tick(still(new Pos(1, 1, 0), 1.5, 0.5)).state());
	}

	@Test
	void aRouteNeedsAStep() {
		assertThrows(IllegalArgumentException.class, () -> new Walker(flat, START, List.of()));
	}

	@Test
	void jumpsOnlyWhenBlockedOnTheGroundBeforeAHigherStep() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(1, 1, 0, Cell.SOLID);
		Walker up = new Walker(g, START, List.of(new Pos(1, 2, 0)));
		assertFalse(up.tick(motion(START, 0.6, 0.5, 0, 0, true, false)).jump(), "not blocked yet");
		assertTrue(up.tick(motion(START, 0.7, 0.5, 0, 0, true, true)).jump());
		assertFalse(up.tick(motion(START, 0.7, 0.5, 0, 0, false, true)).jump(), "already in the air");
		Walker level = new Walker(flat, START, List.of(new Pos(1, 1, 0)));
		assertFalse(level.tick(motion(START, 0.7, 0.5, 0, 0, true, true)).jump(), "blocked on flat ground is no reason to jump");
	}

	@Test
	void keepsTheFacingRightAboveTheStep() {
		TestGrid g = TestGrid.flat(0, 2, 0).set(0, 1, 0, Cell.SOLID);
		Walker w = new Walker(g, new Pos(0, 2, 0), List.of(new Pos(1, 1, 0)));
		assertTrue(Float.isNaN(w.tick(motion(new Pos(1, 2, 0), 1.5, 0.5, 0, 0, false, false)).yaw()));
	}

	@Test
	void brakesBeforeFallingPastTheLanding() {
		TestGrid g = TestGrid.flat(0, 2, 0).column(0, 1, 0, 3);
		Walker w = new Walker(g, new Pos(0, 4, 0), List.of(new Pos(1, 1, 0)));
		Walker.Move m = w.tick(motion(new Pos(1, 3, 0), 1.35, 0.5, 0.12, 0, false, false));
		assertEquals(Walker.Keys.BACK, m.keys());
		assertEquals(-90f, m.yaw(), 1e-3, "facing the way it moves, so back slows it down");
	}

	@Test
	void slidesSlowlyOffALedgeBeforeADrop() {
		for (int[] d : DIRECTIONS) {
			Pos ledge = new Pos(0, 2, 0);
			Pos over = ledge.offset(d[0], 0, d[1]);
			Walker w = new Walker(TestGrid.flat(-1, 1, 0).set(0, 1, 0, Cell.SOLID), ledge, List.of(over.down(1)));
			String toward = " toward " + d[0] + "," + d[1];
			assertEquals(Walker.Keys.FORWARD, w.tick(fromCenter(ledge, d, 0.4, 0.118)).keys(), "not at the edge yet" + toward);
			assertEquals(Walker.Keys.NONE, w.tick(fromCenter(over, d, 0.6, 0.118)).keys(), "0.26 blocks of slide are enough" + toward);
			assertEquals(Walker.Keys.FORWARD, w.tick(fromCenter(over, d, 0.7, 0)).keys(), "stopped on the ledge" + toward);
		}
	}

	@Test
	void isStuckWhenAStepTakesTooLong() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0)));
		for (int i = 0; i < Walker.STEP_TICKS; i++) assertEquals(Walker.State.WALKING, w.tick(still(START, 0.5, 0.5)).state());
		assertEquals(Walker.State.STUCK, w.tick(still(START, 0.5, 0.5)).state());
	}

	@Test
	void eachStepGetsItsOwnTimeAndTheWalkEndsWithinMaxTicks() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0), new Pos(2, 1, 0)));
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
			Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0)));
			assertEquals(Walker.State.OFF_ROUTE, w.tick(still(feet, feet.x() + 0.5, feet.z() + 0.5)).state(), "at " + feet);
		}
	}

	@Test
	void brakesBeforeAnsweringThatItWasMovedOffTheRoute() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0)));
		Walker.Move m = w.tick(motion(new Pos(0, 1, 1), 0.5, 1.5, 0, 0.3, true, false));
		assertEquals(Walker.State.WALKING, m.state());
		assertEquals(Walker.Keys.BACK, m.keys());
		assertEquals(0f, m.yaw(), 1e-3, "facing south, the way it slides");
		assertEquals(Walker.State.OFF_ROUTE, w.tick(still(START, 0.5, 0.5)).state(), "back on the route is too late");
	}

	@Test
	void endsWhenTheNextStepCanNoLongerBeMade() {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		Walker w = new Walker(g, START, List.of(new Pos(1, 1, 0)));
		assertEquals(Walker.State.WALKING, w.tick(still(START, 0.5, 0.5)).state());
		g.set(1, 0, 0, Cell.OPEN);
		assertEquals(Walker.State.WAY_CHANGED, w.tick(still(START, 0.5, 0.5)).state());
	}

	@Test
	void inTheGoalItBrakesUntilBrakingWouldPushItBack() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0)));
		Walker.Move fast = w.tick(motion(new Pos(1, 1, 0), 1.3, 0.5, 0.118, 0, true, false));
		assertEquals(Walker.Keys.BACK, fast.keys());
		assertEquals(-90f, fast.yaw(), 1e-3, "facing the way it moves");
		Walker.Move slow = w.tick(motion(new Pos(1, 1, 0), 1.5, 0.5, 0.048, 0, true, false));
		assertEquals(Walker.Keys.NONE, slow.keys(), "less than half a push of 0.098");
		assertEquals(Walker.State.WALKING, slow.state(), "0.106 blocks of slide are left");
	}

	@Test
	void hasNotArrivedWhileSlidingOutOfTheGoal() {
		Pos goal = new Pos(1, 1, 0);
		for (int[] d : DIRECTIONS) {
			Walker w = new Walker(flat, START, List.of(goal));
			Motion m = motion(goal, 1.5 + 0.45 * d[0], 0.5 + 0.45 * d[1], 0.04 * d[0], 0.04 * d[1], true, false);
			assertEquals(Walker.State.WALKING, w.tick(m).state(), "0.05 blocks from the edge with 0.09 to slide, toward " + d[0] + "," + d[1]);
		}
	}

	@Test
	void landsBeforeAnsweringThatItWasMovedOffTheRoute() {
		Walker w = new Walker(flat, START, List.of(new Pos(1, 1, 0)));
		Pos off = new Pos(0, 1, 1);
		assertEquals(Walker.State.WALKING, w.tick(motion(off, 0.5, 1.5, 0, 0, false, false)).state());
		assertEquals(Walker.State.OFF_ROUTE, w.tick(still(off, 0.5, 1.5)).state());
	}

	@Test
	void afterATurnItBrakesBeforeTheSideOfTheBodyLeavesTheBlock() {
		Pos corner = new Pos(1, 1, 0);
		for (int[] d : DIRECTIONS) {
			Walker w = new Walker(flat, START, List.of(corner, corner.offset(d[1], 0, d[0])));
			assertEquals(Walker.Keys.FORWARD, w.tick(motion(corner, 1.5, 0.5, 0.08 * d[0], 0.08 * d[1], true, false)).keys(),
				"the middle comes to rest 0.32 blocks from the edge, toward " + d[0] + "," + d[1]);
			assertEquals(Walker.Keys.BACK, w.tick(motion(corner, 1.5 + 0.1 * d[0], 0.5 + 0.1 * d[1], 0.08 * d[0], 0.08 * d[1], true, false)).keys(),
				"0.22 blocks from the edge, less than half a body, toward " + d[0] + "," + d[1]);
		}
	}

	private float yawToward(Pos step) {
		return new Walker(flat, START, List.of(step)).tick(still(START, 0.5, 0.5)).yaw();
	}

	/** On the ground, this far from the middle of the start block and moving away from it in the direction {@code d}. */
	private static Motion fromCenter(Pos feet, int[] d, double distance, double speed) {
		return motion(feet, 0.5 + distance * d[0], 0.5 + distance * d[1], speed * d[0], speed * d[1], true, false);
	}

	private static Motion still(Pos feet, double x, double z) {
		return motion(feet, x, z, 0, 0, true, false);
	}

	/** On ordinary ground, or in the air. */
	private static Motion motion(Pos feet, double x, double z, double vx, double vz, boolean onGround, boolean blocked) {
		return new Motion(feet, x, z, vx, vz, onGround, blocked, Body.push(onGround, Body.MOVEMENT_SPEED, Body.FRICTION),
			Body.keep(onGround, Body.FRICTION));
	}
}
