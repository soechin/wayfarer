package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WalkerTest {
	private static final Pos START = new Pos(0, 1, 0);

	@Test
	void facesTheCenterOfTheNextStep() {
		assertEquals(-90f, yawToward(new Pos(1, 1, 0)), 1e-3, "east");
		assertEquals(0f, yawToward(new Pos(0, 1, 1)), 1e-3, "south");
		assertEquals(90f, yawToward(new Pos(-1, 1, 0)), 1e-3, "west");
		assertEquals(180f, Math.abs(yawToward(new Pos(0, 1, -1))), 1e-3, "north");
	}

	@Test
	void movesOnWhenStandingInTheStep() {
		Walker w = new Walker(List.of(new Pos(1, 1, 0), new Pos(1, 1, 1)));
		assertEquals(Walker.State.WALKING, w.tick(START, 0.5, 0.5, true, false).state());
		Walker.Move m = w.tick(new Pos(1, 1, 0), 1.5, 0.5, true, false);
		assertEquals(Walker.State.WALKING, m.state());
		assertEquals(0f, m.yaw(), 1e-3, "now heading south to the second step");
		assertEquals(Walker.State.ARRIVED, w.tick(new Pos(1, 1, 1), 1.5, 1.1, true, false).state());
	}

	@Test
	void aStepIsNotReachedInTheAir() {
		Walker w = new Walker(List.of(new Pos(1, 0, 0)));
		assertEquals(Walker.State.WALKING, w.tick(new Pos(1, 0, 0), 1.5, 0.5, false, false).state());
		assertEquals(Walker.State.ARRIVED, w.tick(new Pos(1, 0, 0), 1.5, 0.5, true, false).state());
	}

	@Test
	void anEmptyRouteHasArrived() {
		assertEquals(Walker.State.ARRIVED, new Walker(List.of()).tick(START, 0.5, 0.5, true, false).state());
	}

	@Test
	void jumpsOnlyWhenBlockedOnTheGroundBeforeAHigherStep() {
		Walker up = new Walker(List.of(new Pos(1, 2, 0)));
		assertFalse(up.tick(START, 0.6, 0.5, true, false).jump(), "not blocked yet");
		assertTrue(up.tick(START, 0.7, 0.5, true, true).jump());
		assertFalse(up.tick(START, 0.7, 0.5, false, true).jump(), "already in the air");
		Walker flat = new Walker(List.of(new Pos(1, 1, 0)));
		assertFalse(flat.tick(START, 0.7, 0.5, true, true).jump(), "blocked on flat ground is no reason to jump");
	}

	@Test
	void keepsTheFacingRightAboveTheStep() {
		Walker w = new Walker(List.of(new Pos(1, 0, 0)));
		assertTrue(Float.isNaN(w.tick(new Pos(1, 1, 0), 1.5, 0.5, false, false).yaw()));
	}

	@Test
	void isStuckWhenAStepTakesTooLong() {
		Walker w = new Walker(List.of(new Pos(1, 1, 0)));
		for (int i = 0; i < Walker.STEP_TICKS; i++) assertEquals(Walker.State.WALKING, w.tick(START, 0.5, 0.5, true, true).state());
		assertEquals(Walker.State.STUCK, w.tick(START, 0.5, 0.5, true, true).state());
	}

	@Test
	void eachStepGetsItsOwnTimeAndTheWalkEndsWithinMaxTicks() {
		Walker w = new Walker(List.of(new Pos(1, 1, 0), new Pos(2, 1, 0)));
		int ticks = 0;
		for (int i = 0; i < Walker.STEP_TICKS; i++, ticks++) w.tick(START, 0.5, 0.5, true, false);
		Walker.State s;
		do {
			s = w.tick(new Pos(1, 1, 0), 1.5, 0.5, true, false).state();
			ticks++;
		} while (s == Walker.State.WALKING);
		assertEquals(Walker.State.STUCK, s);
		assertEquals(w.maxTicks(), ticks, "the slowest walk that does not arrive ends exactly at maxTicks");
	}

	private static float yawToward(Pos step) {
		return new Walker(List.of(step)).tick(START, 0.5, 0.5, true, false).yaw();
	}
}
