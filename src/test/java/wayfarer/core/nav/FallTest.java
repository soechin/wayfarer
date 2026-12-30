package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FallTest {
	/** The floor that is gone, in the column of the body and in the one beside it. */
	private static final Pos GONE = new Pos(0, 0, 0);
	private static final Pos BESIDE = new Pos(1, 0, 0);
	private static final Cell FARMLAND = Cell.of("farmland", false, false, 0.9375);

	private final TestGrid grid = new TestGrid(0, 1);

	@Test
	void lessThanFourBlocksDownIsSafe() {
		grid.set(0, -4, 0, Cell.SOLID);
		assertEquals("4 blocks or more", danger(1, GONE), "4 blocks down");
		grid.set(0, -4, 0, Cell.floor(0.5));
		assertNull(danger(0.25, GONE), "3.75 blocks down, from one partial block onto another");
		grid.set(0, -3, 0, Cell.SOLID);
		assertNull(danger(1, GONE), "3 blocks down");
	}

	@Test
	void whoCanFallFartherIsHurtFromFartherUp() {
		assertTrue(Fall.hurts(4, Body.SAFE_FALL_DISTANCE));
		assertFalse(Fall.hurts(3.99, Body.SAFE_FALL_DISTANCE));
		assertTrue(Fall.hurts(3.9999999, Body.SAFE_FALL_DISTANCE), "vanilla adds a little");
		assertFalse(Fall.hurts(5.9, 5));
		assertTrue(Fall.hurts(6, 5));
	}

	/** Vanilla: a health for each whole block beyond the first 3. */
	@Test
	void costsAHealthForEachBlockBeyondWhatIsSafe() {
		assertEquals(0, Fall.damage(3.99, Body.SAFE_FALL_DISTANCE));
		assertEquals(1, Fall.damage(4, Body.SAFE_FALL_DISTANCE));
		assertEquals(7, Fall.damage(10.9, Body.SAFE_FALL_DISTANCE));
		assertEquals(0, Fall.damage(-2, Body.SAFE_FALL_DISTANCE));
	}

	@Test
	void aFallOntoStairsIsAsDeepAsToTheirLowerHalf() {
		grid.set(0, -3, 0, Cell.stairs(1, 0));
		assertNull(danger(1, GONE), "3 or 3.5 blocks down");
		assertEquals("4 blocks or more", danger(1.5, GONE), "3.5 or 4 blocks down");
	}

	@Test
	void withoutAnyFloorItIsTooDeep() {
		assertEquals("4 blocks or more", danger(1, GONE));
	}

	@Test
	void whatIsNotToBeWalkedOnIsNotToBeFallenOnto() {
		for (Cell cell : List.of(Cell.WATER, Cell.WATERFALL, Cell.AVOID, Cell.HARMFUL, Cell.UNLOADED, Cell.doorway(1, 0))) {
			grid.set(0, -1, 0, cell).set(0, -2, 0, Cell.SOLID);
			assertEquals("onto 0,-1,0", danger(1, GONE), cell.toString());
		}
	}

	@Test
	void aFallDestroysCropsButAStepDoesNot() {
		grid.set(0, -1, 0, FARMLAND);
		assertEquals("onto 0,-1,0", danger(1, GONE));
		assertEquals("onto 0,-1,0", danger(0.5, GONE), "9/16 of a block, as from a slab");
		assertNull(danger(0.4375, GONE), "half a block");
		assertNull(danger(0, GONE), "from a full block beside it");
	}

	@Test
	void theHighestFloorUnderTheBodyStopsIt() {
		grid.set(0, -2, 0, Cell.floor(0.5)).set(1, -2, 0, Cell.SOLID);
		assertNull(danger(1, GONE, BESIDE));
		grid.set(0, -2, 0, FARMLAND);
		assertNull(danger(1, GONE, BESIDE), "farmland, a bit lower than the other");
		grid.set(0, -2, 0, Cell.SOLID).set(1, -2, 0, FARMLAND);
		assertNull(danger(1, GONE, BESIDE), "the same the other way round");
	}

	@Test
	void somethingBadBesideTheFloorIsMetButNotWhatIsBelowIt() {
		grid.set(0, -2, 0, Cell.SOLID).set(1, -2, 0, Cell.HARMFUL);
		assertEquals("onto 1,-2,0", danger(1, GONE, BESIDE));
		grid.set(1, -2, 0, Cell.OPEN).set(1, -3, 0, Cell.HARMFUL);
		assertNull(danger(1, GONE, BESIDE));
	}

	private String danger(double feet, Pos... floor) {
		return Fall.danger(grid, List.of(floor), feet, pos -> pos.x() + "," + pos.y() + "," + pos.z());
	}
}
