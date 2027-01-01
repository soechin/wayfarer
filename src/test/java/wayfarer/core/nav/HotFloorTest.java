package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HotFloorTest {
	/** Hot from x = 1 on. */
	private final TestGrid grid = TestGrid.flat(-5, 5, 0);

	HotFloorTest() {
		for (int x = 1; x <= 5; x++) {
			for (int z = -5; z <= 5; z++) grid.set(x, 0, z, Cell.HOT);
		}
	}

	@Test
	void burnsUnderAnyPartOfTheBody() {
		assertTrue(HotFloor.burns(grid, standing(1.5, 1)));
		assertTrue(HotFloor.burns(grid, standing(0.71, 1)), "with a side over it");
		assertFalse(HotFloor.burns(grid, standing(0.69, 1)), "right beside it");
	}

	@Test
	void burnsWhereTheBodyIsInTheNextTick() {
		assertTrue(HotFloor.burns(grid, walking(0.6, 0.1)));
		assertFalse(HotFloor.burns(grid, walking(0.3, 0.1)), "not yet");
		assertFalse(HotFloor.burns(grid, walking(0.6, -0.1)), "the other way");
	}

	@Test
	void burnsWhereTheyGetOntoItWithoutAJump() {
		assertTrue(HotFloor.burns(grid, standing(1.5, 1.5)), "half a block below the feet");
		assertTrue(HotFloor.burns(grid, standing(0.71, 0.5)), "half a block above them");
		assertFalse(HotFloor.burns(grid, standing(1.5, 2)), "on a ledge above it");
		assertFalse(HotFloor.burns(grid, standing(0.71, 0)), "before a wall of it");
	}

	/** At 0.3 blocks a tick it is 0.67 in two of them. */
	@Test
	void burnsInTheAirOnceTheyLandWithinTwoTicks() {
		assertTrue(HotFloor.burns(grid, inTheAir(1.6, -0.3)));
		assertFalse(HotFloor.burns(grid, inTheAir(1.7, -0.3)), "too high");
		assertFalse(HotFloor.burns(grid, inTheAir(1.1, 0.3)), "on the way up");
		assertFalse(HotFloor.burns(grid, inTheAir(0.9, -0.3)), "past it");
	}

	private static Motion standing(double x, double y) {
		return motion(x, y, 0, 0, true);
	}

	private static Motion walking(double x, double vx) {
		return motion(x, 1, vx, 0, true);
	}

	private static Motion inTheAir(double y, double vy) {
		return motion(1.5, y, 0, vy, false);
	}

	private static Motion motion(double x, double y, double vx, double vy, boolean onGround) {
		return new Motion(x, y, 0.5, vx, vy, 0, onGround, false, Body.push(onGround, Body.MOVEMENT_SPEED, Body.FRICTION), Body.keep(onGround, Body.FRICTION));
	}
}
