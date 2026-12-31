package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The water is at height 0. */
class ShoreTest {
	private static final Pos BLOCK = new Pos(0, 0, 0);
	/** The water is to the north of the block. */
	private static final Pos BOAT = new Pos(0, 0, -1);

	private static Shore beside(Grid land) {
		return Shore.beside(land, BOAT, BLOCK);
	}

	@Test
	void getsOutOntoWhatIsAsHighAsTheWaterOrLower() {
		assertEquals(new Shore(BLOCK.up(1), 1), beside(TestGrid.flat(-3, 3, 0)));
		assertEquals(new Shore(BLOCK, 0), beside(TestGrid.flat(-3, 3, -1)), "one block lower");
		assertEquals(new Shore(BLOCK.up(1), 1.5), beside(TestGrid.flat(-3, 3, 0).set(0, 1, 0, Cell.of("stone_slab", false, false, 0.5))), "a slab on it");
		assertNull(beside(TestGrid.flat(-3, 3, -5)), "far below");
	}

	/** Derived: the top of a boat is 1.09 blocks above the bottom of the water block, and a jump goes 1.25 up. */
	@Test
	void jumpsOntoABankThatIsOneBlockHigher() {
		assertEquals(new Shore(BLOCK.up(2), 2), beside(TestGrid.flat(-3, 3, 0).column(0, 0, 0, 2)));
		assertEquals(new Shore(BLOCK.up(2), 2.25), beside(TestGrid.flat(-3, 3, 1).set(0, 2, 0, Cell.of("snow", false, false, 0.25))), "snow on it");
		assertNull(beside(TestGrid.flat(-3, 3, 1).set(0, 2, 0, Cell.of("stone_slab", false, false, 0.5))), "a slab on it");
		assertNull(beside(TestGrid.flat(-3, 3, 1).column(0, 0, 0, 3)), "two blocks higher");
	}

	@Test
	void needsRoomForTheBody() {
		assertNull(beside(TestGrid.flat(-3, 3, 0).set(0, 2, 0, Cell.SOLID)));
		assertNull(beside(TestGrid.flat(-3, 3, 1).set(0, 3, 0, Cell.SOLID)));
	}

	@Test
	void needsRoomAboveTheBoatForAJump() {
		Pos above = BOAT.up(3);
		assertNull(beside(TestGrid.flat(-3, 3, 1).set(above.x(), above.y(), above.z(), Cell.SOLID)));
		assertNull(beside(TestGrid.flat(-3, 3, 1).set(above.x() - 1, above.y(), above.z() - 1, Cell.SOLID)), "over another corner of it");
		assertEquals(new Shore(BLOCK.up(2), 2), beside(TestGrid.flat(-3, 3, 1).set(above.x(), above.y() + 1, above.z(), Cell.SOLID)), "higher than they jump");
		assertEquals(new Shore(BLOCK.up(1), 1), beside(TestGrid.flat(-3, 3, 0).set(above.x(), above.y(), above.z(), Cell.SOLID)), "without a jump");
	}

	@Test
	void endsOnlyWhereAWalkMayEnd() {
		assertNull(beside(TestGrid.flat(-3, 3, 0).set(1, 0, 0, Cell.of("lava", true, true, 0))), "beside lava");
		assertNull(beside(TestGrid.flat(-3, 3, 1).set(1, 1, 0, Cell.of("lava", true, true, 0))), "beside lava on a higher bank");
	}

	@Test
	void getsOutOverTheTopOfTheBoatOntoAHigherBank() {
		assertTrue(Shore.isOverTheTop(BLOCK.up(2), BLOCK.y()));
		assertFalse(Shore.isOverTheTop(BLOCK.up(1), BLOCK.y()));
		assertFalse(Shore.isOverTheTop(BLOCK, BLOCK.y()), "one block lower");
	}

	/** Derived: the top of a boat comes to rest 1.0858 blocks above the bottom of the water block. */
	@Test
	void holdsThePlayerFromWhenItBeginsToSink() {
		double rest = 8 / 9F + 0.35 * 0.5625;
		assertTrue(Shore.holds(rest + 0.001, -0.0001));
		assertTrue(Shore.holds(rest + 0.001, 0), "at its highest");
		assertTrue(Shore.holds(rest, 0), "at rest");
		assertFalse(Shore.holds(rest + 0.001, 0.0001), "while it rises");
		assertFalse(Shore.holds(rest - 0.001, -0.0001), "below where it comes to rest");
		assertFalse(Shore.holds(rest - 0.001, 0), "at its lowest");
	}

	/** Derived: what floats reaches 1.06 blocks above the bottom of the water block, and the player picks up what is up to 0.5 blocks below their feet. */
	@Test
	void picksUpWhatFloatsOnlyFromALowBank() {
		assertTrue(new Shore(BLOCK.up(1), 1).picksUp());
		assertTrue(new Shore(BLOCK.up(1), 1.5).picksUp(), "from a slab");
		assertFalse(new Shore(BLOCK.up(1), 1.9375).picksUp(), "from a dirt path");
		assertFalse(Shore.picksUp(62, 60));
		assertTrue(Shore.picksUp(61, 60));
		assertTrue(Shore.picksUp(Double.NaN, 60), "out of the water");
	}
}
