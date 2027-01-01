package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A route 6 blocks to the east, over ground whose floor is at height 1. */
class WalkerSprintTest {
	private static final Pos START = new Pos(0, 1, 0);
	private static final List<Pos> ROW = IntStream.rangeClosed(1, 6).mapToObj(x -> new Pos(x, 1, 0)).toList();
	private static final double BLUE_ICE = 0.989;
	/** What is left of the speed of a sprint on ordinary ground after a tick. */
	private static final double SPRINTING = 0.153;
	/** The random grounds reach from 0 to this along x and z. */
	private static final int SIZE = 16;

	private final TestGrid ground = TestGrid.flat(-12, 14, 0);

	@Test
	void sprintsStraightOverOpenGround() {
		Walker.Move m = walker(false).tick(at(0.5, 0));
		assertEquals(Keys.FORWARD, m.keys());
		assertTrue(m.sprint());
	}

	@Test
	void walksFromStepToStep() {
		assertFalse(walker(true).tick(at(0.5, 0)).sprint(), "it has to keep to the steps");
		for (int x = 0; x <= 6; x++) ground.set(x, 1, 1, Cell.HARMFUL);
		assertFalse(walker(false).tick(at(0.5, 0)).sprint(), "past fire");
	}

	@Test
	void beginsNoShortSprint() {
		assertTrue(walker(false).tick(at(3.4, 0)).sprint(), "3.1 blocks before the middle of the last step");
		assertFalse(walker(false).tick(at(3.6, 0)).sprint());
	}

	/** It slides 0.34 blocks. */
	@Test
	void walksTheEndOfAStraightWay() {
		Walker w = walker(false);
		w.tick(at(0.5, 0));
		assertTrue(w.tick(at(5.1, SPRINTING)).sprint());
		assertFalse(w.tick(at(5.2, SPRINTING)).sprint());
		assertFalse(w.tick(at(5.1, SPRINTING)).sprint(), "once it walks, it does not begin again there");
	}

	/** It slides 2.5 blocks. */
	@Test
	void slowsDownEarlierOnIce() {
		Walker w = walker(false);
		w.tick(moving(0.5, 0.5, 0, 0, BLUE_ICE));
		assertTrue(w.tick(moving(2.9, 0.5, 0.25, 0, BLUE_ICE)).sprint());
		assertFalse(w.tick(moving(3.1, 0.5, 0.25, 0, BLUE_ICE)).sprint());
	}

	@Test
	void walksBackToTheRouteAfterAPush() {
		ground.set(2, 1, 1, Cell.HARMFUL);
		Walker.Move m = walker(false).tick(moving(3.35, 2.5, 0, 0, Body.FRICTION));
		assertEquals(Keys.FORWARD, m.keys());
		assertFalse(m.sprint(), "beside the fire");
	}

	@Test
	void walksOnWhereTheStraightWayEnds() {
		Walker w = walker(false);
		assertTrue(w.tick(at(0.5, 0)).sprint());
		for (int x = 0; x <= 6; x++) ground.set(x, 1, 1, Cell.HARMFUL);
		assertFalse(w.tick(at(0.7, SPRINTING)).sprint());
	}

	/** It heads for the last step, which is the sixth. */
	@Test
	void theWayTellsToWhichStepItSprints() {
		Walker w = walker(false);
		assertEquals(0, w.way().sprinted(), "before it sets out");
		w.tick(at(0.5, 0));
		assertEquals(new Way.Spot(5.5, 1, 0.5), w.way().ahead().get(w.way().sprinted()));
		w.tick(at(3.6, SPRINTING));
		assertEquals(new Way.Spot(5.5, 1, 0.5), w.way().ahead().get(w.way().sprinted()));
		w.tick(at(5.2, SPRINTING));
		assertEquals(0, w.way().sprinted(), "once it walks");
	}

	@Test
	void theWayTellsOfNoSprintAfterAWalkThatFailed() {
		Walker w = walker(false);
		w.tick(at(0.5, 0));
		ground.breathing(new Pos(4, 1, 0));
		assertEquals(Walker.State.IN_BREATH, w.tick(at(0.5, 0)).state());
		assertEquals(0, w.way().sprinted());
	}

	/** Moves the player as vanilla does, over random ground with walls, fires and deep holes. */
	@Test
	void touchesNothingAtASprint() {
		Random random = new Random(1);
		int sprinted = 0;
		for (int i = 0; i < 400; i++) {
			TestGrid grid = TestGrid.flat(0, SIZE, 0);
			for (int x = 0; x <= SIZE; x++) {
				for (int z = 0; z <= SIZE; z++) {
					int what = random.nextInt(40);
					if (what < 2) grid.column(x, 1, z, 2);
					else if (what == 2) grid.set(x, 1, z, Cell.HARMFUL);
					else if (what == 3) grid.set(x, 0, z, Cell.OPEN);
				}
			}
			Pos from = new Pos(random.nextInt(SIZE + 1), 1, random.nextInt(SIZE + 1));
			Pos to = new Pos(random.nextInt(SIZE + 1), 1, random.nextInt(SIZE + 1));
			if (!grid.standable(from) || !grid.standable(to)) continue;
			PathFinder.Result route = PathFinder.find(grid, from, Goal.at(to));
			if (route.found() && !route.steps().isEmpty()) sprinted += walk(grid, from, route.steps(), i % 2 == 0 ? Body.FRICTION : BLUE_ICE, "ground " + i);
		}
		assertTrue(sprinted > 0);
	}

	/** Answers in how many ticks it sprinted. */
	private static int walk(TestGrid grid, Pos from, List<Pos> steps, double friction, String where) {
		Walker w = new Walker(grid, from, steps, false);
		Ground ground = new Ground(grid);
		Motion m = moving(from.x() + 0.5, from.z() + 0.5, 0, 0, friction);
		double yaw = 0;
		int sprinted = 0;
		List<Motion> way = new ArrayList<>();
		Walker.Move move = w.tick(m);
		while (move.state() == Walker.State.WALKING) {
			way.add(m);
			if (!Float.isNaN(move.yaw())) yaw = move.yaw();
			if (move.sprint()) sprinted++;
			double push = m.push() * (move.sprint() ? Stride.SPRINT : 1);
			double vx = m.vx() + push * move.keys().x(yaw);
			double vz = m.vz() + push * move.keys().z(yaw);
			m = moving(m.x() + vx, m.z() + vz, vx * m.keep(), vz * m.keep(), friction);
			assertFalse(ground.isBlocked(from, m.x(), m.z(), 1), () -> "in a wall on " + where + " after " + way);
			assertEquals(0, ground.danger(from, m.x(), m.z(), false), () -> "over danger on " + where + " after " + way);
			move = w.tick(m);
		}
		assertEquals(Walker.State.ARRIVED, move.state(), where);
		return sprinted;
	}

	private Walker walker(boolean keepsToSteps) {
		return new Walker(ground, START, ROW, keepsToSteps);
	}

	/** In the middle of the row, on ordinary ground. */
	private static Motion at(double x, double vx) {
		return moving(x, 0.5, vx, 0, Body.FRICTION);
	}

	private static Motion moving(double x, double z, double vx, double vz, double friction) {
		return new Motion(x, 1, z, vx, 0, vz, true, false, Body.push(true, Body.MOVEMENT_SPEED, friction), Body.keep(true, friction));
	}
}
