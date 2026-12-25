package wayfarer.core.nav;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Ground.Column;
import wayfarer.core.nav.Ground.Side;

import java.util.List;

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
	void isAvoidedWhenItDoesNotHurt() {
		assertColumn(Side.AVOIDED, null, Double.NEGATIVE_INFINITY, flat().set(1, 1, 0, Cell.AVOID));
		assertColumn(Side.AVOIDED, null, Double.NEGATIVE_INFINITY, flat().set(1, 0, 0, Cell.AVOID));
		assertFalse(new Ground(flat().set(1, 1, 0, Cell.AVOID)).isClear(FEET, 0.5, 0.5, new Pos(2, 1, 0)));
	}

	@Test
	void findsThePlaceBelowOneInTheAir() {
		Ground ground = new Ground(flat());
		assertEquals(FEET, ground.below(FEET));
		assertEquals(FEET, ground.below(FEET.up(3)));
		assertNull(ground.below(FEET.up(4)), "they would be hurt");
	}

	@Test
	void followsTheFeetFromBlockToBlock() {
		Ground ground = new Ground(flat().set(1, 1, 0, Cell.SOLID).column(-1, 1, 0, 2));
		assertEquals(new Pos(1, 2, 0), ground.onward(FEET, 1.5, 0.5));
		assertEquals(new Pos(1, 2, 0), ground.onward(FEET.up(2), 1.5, 0.5), "from above the ground");
		assertNull(ground.onward(FEET, -0.5, 0.5), "a wall");
		assertNull(ground.onward(FEET.up(9), 1.5, 0.5), "too deep a fall");
	}

	/** From x = 3 on there is no ground. */
	@Test
	void whoIsThrownComesOverDangerUnlessAWallStopsThem() {
		TestGrid edge = new TestGrid(-5, 5);
		for (int x = -5; x < 3; x++) edge.set(x, 0, 0, Cell.SOLID).set(x, 0, 1, Cell.SOLID).set(x, 0, -1, Cell.SOLID);
		assertEquals(0, new Ground(edge).dangerWhenThrown(FEET, 0.5, 0.5, 1, 0, 2));
		assertEquals(1, new Ground(edge).dangerWhenThrown(FEET, 0.5, 0.5, 1, 0, 3), 1e-9);
		assertEquals(1, new Ground(edge).dangerWhenThrown(FEET, 0.5, 0.5, 1, 0, 9), 1e-9, "farther on it is too late");
		assertEquals(0, new Ground(edge).dangerWhenThrown(FEET, 0.5, 0.5, -1, 0, 3));
		assertEquals(0, new Ground(edge.column(2, 1, 0, 2)).dangerWhenThrown(FEET, 0.5, 0.5, 1, 0, 3));
	}

	/** The edge is right behind them, so that only a part of the body is over it after each block. */
	@Test
	void whoIsThrownOverAnEdgeRightBesideThemIsOverItAltogether() {
		TestGrid edge = new TestGrid(-5, 5);
		for (int x = -5; x < 1; x++) edge.set(x, 0, 0, Cell.SOLID).set(x, 0, 1, Cell.SOLID).set(x, 0, -1, Cell.SOLID);
		assertEquals(1, new Ground(edge).dangerWhenThrown(FEET, 0.2, 0.5, 1, 0, 3), 1e-9);
	}

	/** Water, a cobweb or a fence does not hurt, but lava and what is not known may. */
	@Test
	void whoIsThrownDoesNotCareAboutWhatTheyOnlyAvoid() {
		for (Cell avoided : List.of(Cell.AVOID, Cell.PORTAL)) {
			Ground ground = new Ground(flat().set(2, 1, 0, avoided));
			assertEquals(0, ground.dangerWhenThrown(FEET, 0.5, 0.5, 1, 0, 3));
			assertTrue(ground.danger(new Pos(1, 1, 0), 1.8, 0.5) > 0, "but does not walk into it");
		}
		for (Cell harmful : List.of(Cell.HARMFUL, Cell.UNLOADED)) assertEquals(1, new Ground(flat().set(2, 1, 0, harmful)).dangerWhenThrown(FEET, 0.5, 0.5, 1, 0, 3), 1e-9);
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
