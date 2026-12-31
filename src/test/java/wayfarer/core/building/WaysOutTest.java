package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.nav.TestGrid;
import wayfarer.core.observe.Box;

import java.util.List;
import java.util.Map;
import java.util.Set;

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
		return wallWithAGap(SIDE);
	}

	/** @param side how far it goes to each side of the gap */
	private static TestGrid wallWithAGap(int side) {
		TestGrid grid = TestGrid.flat(-side, side, 0);
		for (int x = -side; x <= side; x++) grid.column(x, x == 0 ? 3 : 1, 0, x == 0 ? 1 : 3);
		return grid;
	}

	private static Region region(Grid grid, Pos from) {
		return Region.around(grid.andBack(), from, PathFinder.MAX_VISITED);
	}

	private static boolean parts(Grid grid, Pos block) {
		return parts(grid, Map.of(block, Cell.SOLID));
	}

	private static boolean parts(Grid grid, Map<Pos, Cell> blocks) {
		return WaysOut.parts(grid, blocks, region(grid, SOUTH)::has);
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
	void theWayAroundCanBeAsLongAsALargeBuildingIsWide() {
		int far = 40;
		assertTrue(parts(wallWithAGap(far), GAP), "there is no other gap");
		assertFalse(parts(wallWithAGap(far).set(far, 1, 0, Cell.OPEN).set(far, 2, 0, Cell.OPEN), GAP), "there is one at its end");
	}

	@Test
	void aBlockPartsNothingThatWasNotOneBefore() {
		TestGrid closed = wallWithAGap().set(0, 2, 0, Cell.SOLID);
		assertFalse(parts(closed, GAP), "only one side was reached");
		assertFalse(parts(wallWithAGap(), new Pos(4, 4, 0)), "nobody gets near it");
	}

	/** A floor with a rock on its west side that is two blocks high, and one block as a step up to it. */
	private static TestGrid rockWithAStep() {
		TestGrid grid = TestGrid.flat(-SIDE, SIDE, 0);
		for (int x = -SIDE; x < 0; x++) {
			for (int z = -SIDE; z <= SIDE; z++) grid.column(x, 1, z, 2);
		}
		return grid.set(0, 1, 0, Cell.SOLID);
	}

	/** The same rock with two slabs to jump up over, the lower one at the foot of the higher one. Whoever jumps there has the head three blocks above the lower one. */
	private static TestGrid rockWithSlabs() {
		Cell slab = Cell.of("oak_slab", false, false, 0.5);
		return rockWithAStep().set(0, 2, 0, slab).set(1, 1, 0, slab);
	}

	@Test
	void aBlockOverTheHeadOfWhoeverJumpsFromASlabPartsAboveFromBelow() {
		Pos lower = new Pos(1, 1, 0);
		assertTrue(parts(rockWithSlabs(), lower.up(3)));
		assertFalse(parts(rockWithSlabs(), lower.up(4)), "above the head");
		Grid after = rockWithSlabs().with(Map.of(lower.up(3), Cell.SOLID));
		Pos top = new Pos(-SIDE, 3, 0);
		assertEquals(Set.of(lower, new Pos(1, 1, -1), new Pos(1, 1, 1), new Pos(2, 1, 0)),
			Set.copyOf(WaysOut.cutOff(after, lower.up(3), region(rockWithSlabs(), top)::has, region(after, top))), "the ground, for one on the rock");
	}

	private static boolean partsWithout(Grid grid, Pos block) {
		return WaysOut.parts(grid, Map.of(block, Cell.OPEN), region(grid, SOUTH)::has);
	}

	@Test
	void aStepThatIsDugPartsWhatIsAboveItFromWhatIsBelow() {
		assertTrue(partsWithout(rockWithAStep(), GAP));
		assertFalse(partsWithout(rockWithAStep().set(0, 1, 2, Cell.SOLID), GAP), "there is another step");
		assertFalse(partsWithout(rockWithAStep(), new Pos(-SIDE, 2, 0)), "a hollow in the rock is no more than a step deep");
		assertFalse(partsWithout(TestGrid.flat(-SIDE, SIDE, 0).set(0, 1, 0, Cell.SOLID), GAP), "a single block leads nowhere");
	}

	@Test
	void whoTakesABridgeAwayCutsOffWhatIsBehindIt() {
		TestGrid bridge = TestGrid.flat(-SIDE, SIDE, 0);
		for (int x = -1; x <= 1; x++) {
			for (int z = -SIDE; z <= SIDE; z++) if (z != 0) bridge.set(x, 0, z, Cell.OPEN);
		}
		Pos west = new Pos(-1, 0, 0);
		Region now = region(bridge, new Pos(0, 1, 0));
		Grid after = bridge.with(Map.of(west, Cell.OPEN));
		assertEquals(List.of(new Pos(-2, 1, 0)), WaysOut.cutOff(after, west, now::has, region(after, new Pos(0, 1, 0))), "the land in the west");
		assertEquals(List.of(new Pos(0, 1, 0)), WaysOut.cutOff(after, west, now::has, region(after, new Pos(-2, 1, 0))), "the rest of the bridge");
		assertEquals(List.of(), WaysOut.cutOff(after, west, _ -> false, region(after, new Pos(-2, 1, 0))), "where the player did not get before");
	}

	@Test
	void ofABlockInTwoPlacesBothAreInTheWay() {
		TestGrid wide = wallWithAGap().set(1, 1, 0, Cell.OPEN).set(1, 2, 0, Cell.OPEN);
		assertFalse(parts(wide, GAP), "one goes around the one");
		assertTrue(parts(wide, Map.of(GAP, Cell.AVOID, GAP.offset(1, 0, 0), Cell.AVOID)), "a bed takes both");
	}

	@Test
	void theWorldHasTheBlockInItsPlaceAlone() {
		Grid grid = TestGrid.flat(-1, 1, 0).with(Map.of(GAP, Cell.SOLID));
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
