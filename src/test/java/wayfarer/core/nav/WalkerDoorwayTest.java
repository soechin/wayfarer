package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Through a wall with a door in it, whose floor is at height 1. The body has 0.0125 blocks to spare in the middle of the doorway. */
class WalkerDoorwayTest {
	private static final Pos DOORWAY = new Pos(0, 1, 0);
	private static final double PUSH = Body.push(true, Body.MOVEMENT_SPEED, Body.FRICTION);
	private static final double KEEP = Body.keep(true, Body.FRICTION);
	/** Derived: from the middle of the block to the middle of what the leaf leaves free, half of its thickness. */
	private static final double ASIDE = 3.0 / 32;

	@Test
	void goesPastTheLeafInTheMiddleOfWhatIsFree() {
		Walker w = walker(wall(0, 1, 0, -1), List.of(new Pos(-1, 1, 0), DOORWAY, new Pos(1, 1, 0)));
		w.tick(at(-1.5, 0.5));
		assertEquals(yaw(1.3, ASIDE), w.tick(at(-0.8, 0.5)).yaw(), 1e-3, "in");
		assertEquals(yaw(1.3, ASIDE), w.tick(at(0.2, 0.5)).yaw(), 1e-3, "out");
	}

	/** The leaf reaches 0.1875 blocks into the doorway, and half of the body is 0.3 wide. */
	@Test
	void linesUpBeforeItGoesIn() {
		Walker w = walker(wall(0, 1, 0, -1), List.of(new Pos(-1, 1, 0), DOORWAY, new Pos(1, 1, 0)));
		w.tick(at(-1.5, 0.5));
		assertEquals(yaw(0.2, 0.5 + ASIDE - 0.48), w.tick(at(-0.7, 0.48)).yaw(), 1e-3, "it goes to the middle of this block first");
		assertEquals(yaw(1.2, 0.5 + ASIDE - 0.49), w.tick(at(-0.7, 0.49)).yaw(), 1e-3);
	}

	@Test
	void brakesASlideTowardTheLeaf() {
		Walker w = walker(wall(0, 1, 0, 1), List.of(new Pos(-1, 1, 0), DOORWAY, new Pos(1, 1, 0)));
		w.tick(at(-1.5, 0.5));
		assertEquals(Keys.FORWARD, w.tick(moving(-0.7, 0.4, 0, 0.05)).keys(), "to 0.51");
		Walker.Move m = w.tick(moving(-0.7, 0.4, 0, 0.06));
		assertEquals(Keys.BACK, m.keys(), "to 0.53");
		assertEquals(0, m.yaw(), 1e-3, "looking south");
	}

	/** Moves the player as vanilla does, from places all over the ground on one side to places on the other. */
	@Test
	void runsIntoNeitherLeafNorFrame() {
		for (Pos out : DOORWAY.beside()) {
			for (int leaf : new int[] {-1, 1}) {
				// The wall is across the way, and the leaf along it.
				TestGrid grid = wall(out.z(), out.x(), leaf * out.z(), leaf * out.x());
				for (int aside = -3; aside <= 3; aside++) {
					for (int far = 1; far <= 3; far++) {
						Pos from = new Pos(-far * out.x() + aside * out.z(), 1, -far * out.z() + aside * out.x());
						for (int to = -1; to <= 1; to++) walk(grid, from, new Pos(2 * out.x() + to * out.z(), 1, 2 * out.z() + to * out.x()));
					}
				}
			}
		}
	}

	@Test
	void setsOutInADoorway() {
		for (Pos out : DOORWAY.beside()) {
			for (int leaf : new int[] {-1, 1}) walk(wall(out.z(), out.x(), leaf * out.z(), leaf * out.x()), DOORWAY, new Pos(3 * out.x(), 1, 3 * out.z()));
		}
	}

	@Test
	void endsWhenTheDoorIsClosedInItsWay() {
		TestGrid grid = wall(0, 1, 0, -1);
		Walker w = walker(grid, List.of(new Pos(-1, 1, 0), DOORWAY, new Pos(1, 1, 0)));
		w.tick(at(-1.5, 0.5));
		assertEquals(Walker.State.WALKING, w.tick(at(-0.8, 0.6)).state());
		grid.door(0, 1, 0, -1, 0);
		assertEquals(Walker.State.WAY_CHANGED, w.tick(at(-0.8, 0.6)).state());
	}

	private static void walk(TestGrid grid, Pos from, Pos to) {
		String way = from + " to " + to + " with the door " + grid.cell(DOORWAY);
		List<Pos> steps = PathFinder.find(grid, from, Goal.at(to)).steps();
		assertTrue(steps.contains(DOORWAY) || from.equals(DOORWAY), way);
		Walker w = new Walker(grid, from, steps, false);
		Ground ground = new Ground(grid);
		Motion m = at(from.x() + 0.5, from.z() + 0.5);
		double yaw = 0;
		Walker.Move move = w.tick(m);
		while (move.state() == Walker.State.WALKING) {
			if (!Float.isNaN(move.yaw())) yaw = move.yaw();
			Stride.At next = Stride.of(ground, m.feet(), m, move.keys(), yaw, false, 1).path().getFirst();
			double vx = next.x() - m.x();
			double vz = next.z() - m.z();
			assertEquals(m.vx() + PUSH * move.keys().x(yaw), vx, 1e-9, () -> "stopped by something from " + way);
			assertEquals(m.vz() + PUSH * move.keys().z(yaw), vz, 1e-9, () -> "stopped by something from " + way);
			m = moving(next.x(), next.z(), vx * KEEP, vz * KEEP);
			move = w.tick(m);
		}
		assertEquals(Walker.State.ARRIVED, move.state(), way);
	}

	/** A wall along that direction, with a door that has its leaf on that side. */
	private static TestGrid wall(int x, int z, int leafX, int leafZ) {
		TestGrid grid = TestGrid.flat(-8, 8, 0);
		for (int i = -8; i <= 8; i++) grid.column(i * x, 1, i * z, 3);
		return grid.door(0, 1, 0, leafX, leafZ);
	}

	private static Walker walker(Grid grid, List<Pos> steps) {
		return new Walker(grid, new Pos(-2, 1, 0), steps, false);
	}

	private static float yaw(double dx, double dz) {
		return (float) Math.toDegrees(Math.atan2(-dx, dz));
	}

	private static Motion at(double x, double z) {
		return moving(x, z, 0, 0);
	}

	private static Motion moving(double x, double z, double vx, double vz) {
		return new Motion(x, 1, z, vx, 0, vz, true, false, PUSH, KEEP);
	}
}
