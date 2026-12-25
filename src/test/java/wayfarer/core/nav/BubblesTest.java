package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** In a shaft in stone with a bubble column in it, 5 blocks high. */
class BubblesTest {
	private static final int TOP = 4;
	private static final float NORTH = 180;
	private static final float EAST = -90;
	private static final float SOUTH = 0;
	private static final float WEST = 90;

	private final TestGrid shaft = shaft();

	@Test
	void holdsWhoeverHasAPartOfTheBodyInIt() {
		shaft.set(1, 2, 0, Cell.WATER).set(1, 3, 0, Cell.WATER);
		assertTrue(Bubbles.hold(shaft, at(0.5, 2, 0.5)));
		assertTrue(Bubbles.hold(shaft, at(1.29, 2, 0.5)), "a side of it");
		assertFalse(Bubbles.hold(shaft, at(1.3, 2, 0.5)), "right beside it");
		assertTrue(Bubbles.hold(shaft, at(0.5, -1.7, 0.5)), "the head");
		assertFalse(Bubbles.hold(shaft, at(0.5, -1.8, 0.5)), "right below it");
		assertTrue(Bubbles.hold(shaft, at(0.5, TOP + 0.9, 0.5)), "the feet");
		assertFalse(Bubbles.hold(shaft, at(0.5, TOP + 1, 0.5)), "above it");
	}

	@Test
	void theWayOutLeadsIntoTheWaterBesideIt() {
		shaft.set(0, 2, 1, Cell.WATER);
		assertGoes(SOUTH, at(0.5, 2.3, 0.5));
	}

	@Test
	void theWayOutLeadsToAFloorBesideIt() {
		shaft.set(-1, 0, 0, Cell.OPEN).set(-1, 1, 0, Cell.OPEN);
		assertGoes(WEST, at(0.5, 0, 0.5));
	}

	@Test
	void theWayOutLeadsOntoTheShoreAtTheSurface() {
		shaft.set(1, TOP + 1, 0, Cell.SOLID).set(-1, TOP + 1, 0, Cell.SOLID).set(0, TOP + 1, 1, Cell.SOLID);
		assertGoes(NORTH, at(0.5, TOP + 0.5, 0.5));
		assertNull(Bubbles.out(shaft, at(0.5, TOP - 0.5, 0.5)), "below the surface");
	}

	@Test
	void theWayOutOfSeveralColumnsIsTheShortestOne() {
		shaft.set(1, 2, 0, Cell.BUBBLES).set(2, 2, 0, Cell.BUBBLES).set(3, 2, 0, Cell.WATER);
		assertGoes(EAST, at(0.5, 2, 0.5));
		shaft.set(0, 2, 1, Cell.BUBBLES).set(0, 2, 2, Cell.WATER);
		assertGoes(SOUTH, at(0.5, 2, 0.5));
	}

	/** They are in plain water there. */
	@Test
	void whoeverIsHeldAtASideGoesToTheMiddleOfTheirBlock() {
		shaft.set(1, 2, 0, Cell.WATER).set(1, 3, 0, Cell.WATER);
		assertGoes(EAST, at(1.2, 2, 0.5));
	}

	/** Soul sand is lower than a block, so that the feet are in it and not in the column. */
	@Test
	void whoeverStandsOnSoulSandIsInTheColumnAboveIt() {
		shaft.set(0, -1, 0, Cell.floor(0.875)).set(0, 0, 1, Cell.WATER);
		assertGoes(SOUTH, at(0.5, -0.125, 0.5));
	}

	@Test
	void thereIsNoWayOutBetweenWalls() {
		assertNull(Bubbles.out(shaft, at(0.5, 2, 0.5)));
	}

	private void assertGoes(float yaw, Motion from) {
		Walker.Move out = Bubbles.out(shaft, from);
		assertEquals(yaw, Math.abs(out.yaw()) == 180 ? 180 : out.yaw(), 0.01);
		assertEquals(Keys.FORWARD, out.keys());
		assertTrue(out.jump(), "against the pull, and onto the shore");
	}

	private static Motion at(double x, double y, double z) {
		return new Motion(x, y, z, 0, 0, 0, false, false, Body.push(false, Body.MOVEMENT_SPEED, Body.FRICTION), Body.keep(false, Body.FRICTION));
	}

	private static TestGrid shaft() {
		TestGrid shaft = new TestGrid(-4, 4);
		for (int x = -4; x <= 4; x++) {
			for (int z = -4; z <= 4; z++) shaft.column(x, -1, z, TOP + 2);
		}
		for (int y = 0; y <= TOP; y++) shaft.set(0, y, 0, Cell.BUBBLES);
		return shaft;
	}
}
