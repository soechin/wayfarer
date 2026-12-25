package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MovesTest {
	private static final Pos START = new Pos(0, 1, 0);

	/** Two columns side by side: the start, on a full block, and its neighbor to the east. */
	private final TestGrid grid = new TestGrid(0, 1).set(0, 0, 0, Cell.SOLID);

	@Test
	void stepsUpOneBlock() {
		grid.set(1, 1, 0, Cell.SOLID);
		assertEquals(List.of(new Pos(1, 2, 0)), reached(START));
	}

	@Test
	void noStepUpWithoutHeadroomForTheJump() {
		grid.set(1, 1, 0, Cell.SOLID).set(0, 3, 0, Cell.SOLID);
		assertEquals(List.of(), reached(START));
	}

	@Test
	void aPartialBlockCanBeSteppedOnto() {
		grid.set(1, 1, 0, Cell.floor(0.5));
		assertEquals(List.of(new Pos(1, 1, 0)), reached(START));
	}

	@Test
	void whatCanBeClimbedDependsOnTheHeightOfTheFeet() {
		Pos onPartial = new Pos(0, 0, 0);
		grid.set(1, 1, 0, Cell.SOLID).set(0, 0, 0, Cell.floor(0.5));
		assertEquals(List.of(), reached(onPartial), "1.5 blocks up");
		grid.set(0, 0, 0, Cell.floor(0.875));
		assertEquals(List.of(new Pos(1, 2, 0)), reached(onPartial), "1.125 blocks up");
	}

	@Test
	void steppingUpHalfABlockNeedsRoomForTheHeadToo() {
		grid.set(1, 1, 0, Cell.floor(0.5)).set(0, 3, 0, Cell.SOLID);
		assertEquals(List.of(), reached(START), "a ceiling over the start");
		grid.set(0, 3, 0, Cell.OPEN).set(1, 3, 0, Cell.SOLID);
		assertEquals(List.of(), reached(START), "a ceiling over the partial block");
	}

	@Test
	void doesNotFallOntoFarmland() {
		Cell farmland = Cell.of("farmland", false, false, 0.9375);
		grid.set(1, 0, 0, farmland);
		assertEquals(List.of(new Pos(1, 0, 0)), reached(START), "hardly lower");
		grid.set(1, 0, 0, Cell.OPEN).set(1, -1, 0, farmland);
		assertEquals(List.of(), reached(START), "a block lower");
	}

	@Test
	void dropsLessThanFourBlocks() {
		grid.set(1, -4, 0, Cell.SOLID);
		assertEquals(List.of(), reached(START), "4 blocks down");
		grid.set(1, -3, 0, Cell.floor(0.5));
		assertEquals(List.of(new Pos(1, -3, 0)), reached(START), "3.5 blocks down, onto a slab");
		grid.set(1, -3, 0, Cell.SOLID);
		assertEquals(List.of(new Pos(1, -2, 0)), reached(START), "3 blocks down");
	}

	@Test
	void doesNotStepOffALedgeWithoutHeadroom() {
		grid.set(1, -1, 0, Cell.SOLID).set(1, 2, 0, Cell.SOLID);
		assertEquals(List.of(), reached(START));
	}

	@Test
	void doesNotFallIntoWhatItAvoids() {
		grid.set(1, 0, 0, Cell.AVOID).set(1, -3, 0, Cell.SOLID);
		assertEquals(List.of(), reached(START));
	}

	@Test
	void stairsAreTwoHalfStepsFromTheirLowSideOnly() {
		Pos beside = new Pos(0, 1, 1);
		Pos onStairs = new Pos(1, 2, 1);
		grid.set(0, 0, 1, Cell.SOLID).set(1, 1, 1, Cell.stairs(-1, 0));
		assertEquals(0.5, Moves.step(grid, beside, onStairs));
		assertEquals(-0.5, Moves.step(grid, onStairs, beside));
		grid.set(1, 1, 1, Cell.stairs(1, 0));
		assertEquals(1, Moves.step(grid, beside, onStairs), "from behind");
	}

	@Test
	void walkingUpAStepCostsNoMoreThanFlatGround() {
		assertEquals(Moves.ticks(0), Moves.ticks(0.5));
	}

	@Test
	void deeperDropsCostMoreAndEveryMoveCostsAtLeastAFlatStep() {
		assertTrue(Moves.ticks(0) < Moves.ticks(-1));
		assertTrue(Moves.ticks(-1) < Moves.ticks(-2));
		assertTrue(Moves.ticks(-2) < Moves.ticks(-3));
		assertTrue(Moves.ticks(0) < Moves.ticks(1));
	}

	/** Otherwise rounding would decide which of two routes that take equally long is found. */
	@Test
	void timesAddUpExactly() {
		double sum = 0;
		for (int i = 0; i < 300; i++) sum += Moves.ticks(0);
		assertEquals(300 * Moves.ticks(0), sum);
		assertEquals(Moves.ticks(1) + Moves.ticks(0) + Moves.ticks(-1), Moves.ticks(0) + Moves.ticks(-1) + Moves.ticks(1));
	}

	private List<Pos> reached(Pos from) {
		return Moves.from(grid, from).stream().map(Moves.Move::to).toList();
	}
}
