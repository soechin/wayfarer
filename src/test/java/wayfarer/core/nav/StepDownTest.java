package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player stands on a fence, which is on a floor at height 0, unless it says otherwise. */
class StepDownTest {
	private static final Pos SOUTH = new Pos(0, 1, 1);

	@Test
	void goesToTheNearestPlaceBesideThem() {
		assertEquals(SOUTH, from(flat(), on(2.5, 0.6)));
		assertEquals(new Pos(0, 1, -1), from(flat(), on(2.5, 0.4)));
	}

	@Test
	void comesDownRightThereFromTheEdgeOfSomething() {
		TestGrid beside = TestGrid.flat(-5, 5, 0).set(1, 1, 1, Cell.AVOID);
		for (double y : new double[] {1.875, 2, 2.5}) {
			Motion edge = new Motion(0.8, y, 0.8, 0, 0, 0, true, false, 0.1, 0.5);
			assertEquals(new Pos(0, 1, 0), from(beside, edge), "from " + y);
			assertFalse(StepDown.isDown(beside, edge, new Pos(0, 1, 0)), "still up there at " + y);
		}
	}

	/** As on a shulker, which the grid does not know. */
	@Test
	void doesNotComeDownIntoWhatHoldsThemUp() {
		TestGrid floor = TestGrid.flat(-5, 5, 0);
		Pos here = new Pos(0, 1, 0);
		assertEquals(here, from(floor, on(2, 0.6)));
		assertEquals(SOUTH, StepDown.from(floor, on(2, 0.6), here::equals));
	}

	@Test
	void ratherGoesWhereItIsHigher() {
		assertEquals(new Pos(0, 2, -1), from(flat().set(0, 1, -1, Cell.SOLID), on(2.5, 0.6)));
		assertEquals(new Pos(0, 3, -1), from(flat().column(0, 1, -1, 2), on(2.5, 0.6)), "a step up is no jump");
	}

	@Test
	void keepsAwayFromDanger() {
		assertEquals(new Pos(1, 1, 0), from(flat().set(0, 1, 2, Cell.HARMFUL), on(2.5, 0.6)), "the south would be nearer");
		TestGrid hurting = flat();
		for (Pos pos : new Pos(0, 1, 0).beside()) hurting.hurting(pos);
		assertNull(from(hurting, on(2.5, 0.6)));
	}

	@Test
	void doesNotGoWhereThereIsNoRoomOrItIsTooDeep() {
		TestGrid walls = flat();
		for (Pos pos : new Pos(0, 1, 0).beside()) walls.column(pos.x(), 1, pos.z(), 3);
		assertNull(from(walls, on(2.5, 0.6)), "two blocks higher than the fence");
		assertNull(from(new TestGrid(-5, 5).set(0, 1, 0, Cell.AVOID), on(2.5, 0.6)), "nothing below");
		TestGrid deep = TestGrid.flat(-5, 5, -2).set(0, 1, 0, Cell.AVOID);
		assertNull(from(deep, on(2.5, 0.6)), "3.5 blocks");
		assertEquals(new Pos(0, -1, 1), from(deep, on(2, 0.6)), "3 blocks");
	}

	@Test
	void isDownWhenTheyStandThere() {
		assertTrue(StepDown.isDown(flat(), at(1, 1.2, true), SOUTH));
		assertFalse(StepDown.isDown(flat(), at(1, 1.2, false), SOUTH), "in the air");
		assertFalse(StepDown.isDown(flat(), at(1, 0.9, true), SOUTH), "beside it");
		assertFalse(StepDown.isDown(flat(), at(2.5, 1.2, true), SOUTH), "a part of the body is still on the fence");
	}

	@Test
	void looksThere() {
		assertEquals(0, StepDown.yaw(on(2.5, 0.5), SOUTH), 1e-6);
		assertEquals(-90, StepDown.yaw(on(2.5, 0.5), new Pos(1, 1, 0)), 1e-6);
	}

	private static Pos from(Grid grid, Motion motion) {
		return StepDown.from(grid, motion, _ -> false);
	}

	private static TestGrid flat() {
		return TestGrid.flat(-5, 5, 0).set(0, 1, 0, Cell.AVOID);
	}

	private static Motion on(double y, double z) {
		return at(y, z, true);
	}

	private static Motion at(double y, double z, boolean onGround) {
		return new Motion(0.5, y, z, 0, 0, 0, onGround, false, 0.1, 0.5);
	}
}
