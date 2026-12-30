package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The water is at height 0. */
class ShoreTest {
	private static final Pos BLOCK = new Pos(0, 0, 0);

	@Test
	void getsOutOntoWhatIsAsHighAsTheWaterOrLower() {
		assertEquals(BLOCK.up(1), Shore.beside(TestGrid.flat(-3, 3, 0), BLOCK));
		assertEquals(BLOCK, Shore.beside(TestGrid.flat(-3, 3, -1), BLOCK), "one block lower");
		assertEquals(BLOCK.up(1), Shore.beside(TestGrid.flat(-3, 3, 0).set(0, 1, 0, Cell.of("stone_slab", false, false, 0.5)), BLOCK), "a slab on it");
	}

	@Test
	void doesNotGetUpOntoAHigherBank() {
		assertNull(Shore.beside(TestGrid.flat(-3, 3, 1).column(0, 0, 0, 2), BLOCK));
		assertNull(Shore.beside(TestGrid.flat(-3, 3, -5), BLOCK), "far below");
	}

	@Test
	void needsRoomForTheBody() {
		assertNull(Shore.beside(TestGrid.flat(-3, 3, 0).set(0, 2, 0, Cell.SOLID), BLOCK));
	}

	@Test
	void endsOnlyWhereAWalkMayEnd() {
		assertNull(Shore.beside(TestGrid.flat(-3, 3, 0).set(1, 0, 0, Cell.of("lava", true, true, 0)), BLOCK), "beside lava");
	}
}
