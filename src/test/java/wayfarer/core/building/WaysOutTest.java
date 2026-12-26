package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.nav.TestGrid;
import wayfarer.core.observe.Box;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaysOutTest {
	private static final int SIDE = 5;
	private static final Pos GAP = new Pos(0, 1, 0);
	private static final Pos SOUTH = new Pos(0, 1, 3);
	private static final Box WALL = new Box(-SIDE, 1, 0, SIDE, 3, 0);

	/** A floor with a wall across it that has one gap, two blocks high. */
	private static TestGrid wallWithAGap() {
		TestGrid grid = TestGrid.flat(-SIDE, SIDE, 0);
		for (int x = -SIDE; x <= SIDE; x++) grid.column(x, x == 0 ? 3 : 1, 0, x == 0 ? 1 : 3);
		return grid;
	}

	private static Region region(Grid grid, Pos from) {
		return Region.around(grid.andBack(), from, WaysOut.AROUND);
	}

	private static boolean parts(Grid grid, Pos block) {
		return WaysOut.parts(grid, block, Cell.SOLID, region(grid, SOUTH)::has);
	}

	@Test
	void aBlockInTheOnlyGapPartsTheTwoSides() {
		assertTrue(parts(wallWithAGap(), GAP), "at the feet");
		assertTrue(parts(wallWithAGap(), GAP.up(1)), "at the head");
	}

	@Test
	void aBlockThatOneCanWalkAroundPartsNothing() {
		assertFalse(parts(TestGrid.flat(-SIDE, SIDE, 0), GAP));
		assertFalse(parts(wallWithAGap().set(3, 1, 0, Cell.OPEN).set(3, 2, 0, Cell.OPEN), GAP), "there is another gap");
	}

	@Test
	void aBlockPartsNothingThatWasNotOneBefore() {
		TestGrid closed = wallWithAGap().set(0, 2, 0, Cell.SOLID);
		assertFalse(parts(closed, GAP), "only one side was reached");
		assertFalse(parts(wallWithAGap(), new Pos(4, 4, 0)), "nobody gets near it");
	}

	@Test
	void theWorldHasTheBlockInItsPlaceAlone() {
		Grid grid = WaysOut.with(TestGrid.flat(-1, 1, 0), GAP, Cell.SOLID);
		assertEquals(Cell.SOLID, grid.cell(GAP));
		for (Pos other : new Pos[] {GAP.offset(1, 0, 0), GAP.up(1), GAP.offset(0, 0, 1)}) assertEquals(Cell.OPEN, grid.cell(other));
	}

	@Test
	void whoeverGetsNoFartherThanTheBuildingIsClosedIn() {
		TestGrid room = TestGrid.flat(-SIDE, SIDE, 0);
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				if (Math.abs(x) == 2 || Math.abs(z) == 2) room.column(x, 1, z, 3);
			}
		}
		Region inside = region(room, GAP);
		assertEquals(9, inside.ticks().size());
		assertTrue(WaysOut.isClosedIn(inside, 9, new Box(-2, 1, -2, 2, 3, 2)), "although they could not get farther before");
		assertTrue(WaysOut.isClosedIn(inside, 9, new Box(-1, 1, -1, 1, 1, 1)), "right up to the edge of the building");
		for (Box part : new Box[] {new Box(0, 1, -1, 1, 1, 1), new Box(-1, 1, -1, 0, 1, 1), new Box(-1, 1, 0, 1, 1, 1), new Box(-1, 1, -1, 1, 1, 0)}) {
			assertFalse(WaysOut.isClosedIn(inside, 9, part), "one gets out of " + part.text());
		}
	}

	@Test
	void whoeverIsInTheSmallerPartIsClosedIn() {
		Region south = region(wallWithAGap().set(0, 1, 0, Cell.SOLID), SOUTH);
		assertEquals(55, south.ticks().size());
		assertTrue(WaysOut.isClosedIn(south, 111, WALL));
		assertFalse(WaysOut.isClosedIn(south, 110, WALL), "the other part is no larger");
	}

	@Test
	void whoeverDoesNotStandIsNot() {
		Region none = region(TestGrid.flat(-SIDE, SIDE, 0), GAP.up(5));
		assertTrue(none.whole() && none.ticks().isEmpty());
		assertFalse(WaysOut.isClosedIn(none, 0, WALL));
		assertFalse(WaysOut.isClosedIn(none, 100, WALL));
	}

	@Test
	void whoeverGetsFartherThanTheSearchIsNot() {
		assertFalse(WaysOut.isClosedIn(Region.around(TestGrid.flat(-SIDE, SIDE, 0), GAP, 5), 1_000, new Box(-9, 1, -9, 9, 1, 9)));
	}
}
