package wayfarer.core.nav;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Ground.Column;
import wayfarer.core.nav.Ground.Side;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player stands on a floor at height 0, with the feet in {@link #FEET}, and something is in the column to the east. */
class GroundTest {
	private static final Pos FEET = new Pos(0, 1, 0);

	@Test
	void isFreeWhereTheyWalkOrFall() {
		assertColumn(Side.FREE, new Pos(1, 1, 0), 1, flat());
		assertColumn(Side.FREE, new Pos(1, 1, 0), 1.5, flat().set(1, 1, 0, Cell.floor(0.5)));
		assertColumn(Side.FREE, new Pos(1, -2, 0), -2, new TestGrid(-5, 5).set(0, 0, 0, Cell.SOLID).set(1, -3, 0, Cell.SOLID));
		assertEquals(new Column(Side.FREE, FEET, 1), new Ground(flat()).column(FEET, 0, 0), "where they are");
	}

	@Test
	void isAClimbWhenTheyHaveToJump() {
		assertColumn(Side.CLIMB, new Pos(1, 2, 0), 2, flat().set(1, 1, 0, Cell.SOLID));
	}

	@Test
	void isAWallWhenItIsTooHighOrThereIsNoRoom() {
		assertColumn(Side.WALL, null, Double.POSITIVE_INFINITY, flat().column(1, 1, 0, 2));
		assertColumn(Side.WALL, null, Double.POSITIVE_INFINITY, flat().set(1, 1, 0, Cell.SOLID).set(1, 3, 0, Cell.SOLID));
	}

	@Test
	void isDangerWhenItHurtsOrIsTooDeep() {
		assertColumn(Side.DANGER, null, Double.NEGATIVE_INFINITY, flat().set(1, 1, 0, Cell.HARMFUL));
		assertColumn(Side.DANGER, null, Double.NEGATIVE_INFINITY, flat().set(1, 0, 0, Cell.HARMFUL));
		assertColumn(Side.DANGER, null, Double.NEGATIVE_INFINITY, new TestGrid(-5, 5).set(0, 0, 0, Cell.SOLID).set(1, -4, 0, Cell.SOLID));
	}

	@Test
	void findsThePlaceBelowOneInTheAir() {
		Ground ground = new Ground(flat());
		assertEquals(FEET, ground.below(FEET));
		assertEquals(FEET, ground.below(FEET.up(3)));
		assertNull(ground.below(FEET.up(4)), "they would be hurt");
	}

	@Test
	void theBodyTouchesWhatIsWithinHalfItsWidth() {
		Ground ground = new Ground(flat().column(1, 1, 0, 2));
		assertTrue(ground.touches(FEET, 0.71, 0.5, Side.WALL));
		assertFalse(ground.touches(FEET, 0.7, 0.5, Side.WALL), "right at it");
		assertFalse(ground.touches(FEET, 0.71, 0.5, Side.DANGER), "it is something else");
		assertTrue(ground.touches(FEET, 0.71, 1.2, Side.WALL), "at the corner");
	}

	@Test
	void theBodyRunsIntoWhatIsHigherThanItsFeet() {
		Ground step = new Ground(flat().set(1, 1, 0, Cell.SOLID));
		assertTrue(step.isBlocked(FEET, 0.71, 0.5, 1.9));
		assertFalse(step.isBlocked(FEET, 0.71, 0.5, 2));
		assertFalse(step.isBlocked(FEET, 0.7, 0.5, 1));
		assertTrue(new Ground(flat().column(1, 1, 0, 2)).isBlocked(FEET, 0.71, 0.5, 9), "a wall has no top that they get to");
	}

	@Test
	void theBodyLandsOnTheHighestFloorBelowIt() {
		Ground step = new Ground(flat().set(1, 1, 0, Cell.SOLID));
		assertEquals(2, step.floor(FEET, 0.71, 0.5, 2.3));
		assertEquals(1, step.floor(FEET, 0.71, 0.5, 1.9), "it is still beside the step");
		assertEquals(1, step.floor(FEET, 0.7, 0.5, 2.3));
		assertEquals(Double.NEGATIVE_INFINITY, step.floor(FEET, 0.7, 0.5, 0.5));
	}

	@Test
	void dangerIsThePartOfTheBodyOverIt() {
		Ground ground = new Ground(flat().set(1, 0, 0, Cell.HARMFUL));
		assertEquals(0, ground.danger(FEET, 0.7, 0.5), 1e-9);
		assertEquals(0.5, ground.danger(FEET, 1, 0.5), 1e-9);
		assertEquals(0.25, ground.danger(FEET, 1, 1), 1e-9, "at the corner");
	}

	@Test
	void aWayIsClearWithoutAWallOrDangerBesideIt() {
		Pos to = new Pos(3, 1, 3);
		assertTrue(isClear(flat(), to));
		assertTrue(isClear(flat().set(2, 0, 0, Cell.HARMFUL).column(0, 1, 2, 2), to), "it is not on the way");
		assertFalse(isClear(flat().set(2, 0, 1, Cell.HARMFUL), to), "the side of the body would be over it");
		assertFalse(isClear(flat().column(2, 1, 2, 2), to), "a wall");
		assertTrue(isClear(flat(), FEET), "they are there");
	}

	@Test
	void aWayIsClearOverStepsButNotToAnotherFloor() {
		TestGrid step = flat();
		for (int x = 2; x <= 5; x++) {
			for (int z = -5; z <= 5; z++) step.set(x, 1, z, Cell.SOLID);
		}
		assertTrue(isClear(step, new Pos(4, 2, 0)));
		assertFalse(isClear(step, new Pos(4, 5, 0)), "it is above");
	}

	@Test
	void aWayIsLevelWithoutAStepUpOrDown() {
		Pos to = new Pos(3, 1, 3);
		assertTrue(isLevel(flat(), to));
		assertTrue(isLevel(flat().set(2, 0, 1, Cell.floor(0.9375)), to), "a dirt path");
		assertFalse(isLevel(flat().set(2, 0, 1, Cell.floor(0.875)), to), "soul sand");
		assertFalse(isLevel(flat().set(2, 1, 1, Cell.floor(0.125)), to), "up by as much");
		assertFalse(isLevel(flat().set(2, 1, 1, Cell.SOLID), to), "a step up");
		assertFalse(isLevel(flat().set(2, 0, 1, Cell.OPEN).set(2, -1, 1, Cell.SOLID), to), "a step down");
		assertFalse(isLevel(flat().column(2, 1, 1, 2), to), "a wall");
		assertFalse(isLevel(flat().set(2, 0, 1, Cell.HARMFUL), to), "danger");
		assertTrue(isLevel(flat().set(3, 0, 1, Cell.HARMFUL), to), "danger beside it");
	}

	@Test
	void aWayIsOpenWithoutDangerBesideIt() {
		Pos to = new Pos(3, 1, 3);
		assertTrue(isOpen(flat(), to, 0));
		assertFalse(isOpen(flat().set(2, 1, 1, Cell.floor(0.5)), to, 0), "it is not level");
		assertFalse(isOpen(flat().set(3, 0, 1, Cell.HARMFUL), to, 0), "fire");
		assertFalse(isOpen(flat().set(3, 0, 1, Cell.OPEN), to, 0), "a deep drop");
		assertTrue(isOpen(flat().set(3, 1, 0, Cell.HARMFUL), new Pos(1, 1, 3), 0), "it is far enough away");
	}

	@Test
	void aWayIsOpenOnlyWithTheRoomThatItNeeds() {
		TestGrid wall = flat().column(1, 1, 1, 2);
		Pos east = new Pos(3, 1, 0);
		assertTrue(isOpen(wall, east, 0.2), "right at the wall");
		assertFalse(isOpen(wall, east, 0.21));
	}

	private static boolean isLevel(Grid grid, Pos to) {
		return new Ground(grid).isLevel(FEET, 0.5, 0.5, to);
	}

	private static boolean isOpen(Grid grid, Pos to, double room) {
		return new Ground(grid).isOpen(FEET, 0.5, 0.5, to, room);
	}

	private static boolean isClear(Grid grid, Pos to) {
		return new Ground(grid).isClear(FEET, 0.5, 0.5, to);
	}

	private static TestGrid flat() {
		return TestGrid.flat(-5, 5, 0);
	}

	private static void assertColumn(Side side, Pos feet, double floor, Grid grid) {
		assertEquals(new Column(side, feet, floor), new Ground(grid).column(FEET, 1, 0));
	}
}
