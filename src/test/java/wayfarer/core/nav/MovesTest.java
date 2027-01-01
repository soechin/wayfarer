package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

	/** The feet on soul sand are in the block itself, and on a full block in the one above, so the blocks that they are in do not tell it. */
	@Test
	void whetherAJumpGetsBackUpDependsOnTheHeightsOfBothFloors() {
		Cell soulSand = Cell.floor(0.875);
		Place full = Place.of(new Pos(0, 1, 0), Cell.OPEN, Cell.SOLID);
		assertTrue(Moves.canClimb(Place.of(new Pos(1, -1, 0), soulSand, Cell.SOLID), full), "1.125 blocks up, and two blocks for the feet");
		assertFalse(Moves.canClimb(Place.of(new Pos(1, 0, 0), Cell.OPEN, Cell.SOLID), Place.of(new Pos(0, 1, 0), soulSand, Cell.SOLID)),
			"1.875 blocks up, and one block for the feet");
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

	/** It is 9/16 of a block down there, which can trample the crop. */
	@Test
	void doesNotStepDownOntoFarmlandFromHalfABlock() {
		grid.set(1, 0, 0, Cell.of("farmland", false, false, 0.9375)).set(0, 1, 0, Cell.floor(0.5));
		assertEquals(List.of(), reached(START), "from a slab");
		grid.set(0, 1, 0, Cell.stairs(1, 0));
		assertEquals(List.of(), reached(START.up(1)), "from the low side of stairs");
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
	void theLeafOfADoorBarsOneSideOnly() {
		Pos doorway = new Pos(5, 1, 5);
		for (Pos leaf : doorway.beside()) {
			TestGrid g = TestGrid.flat(0, 9, 0).door(5, 1, 5, leaf.x() - 5, leaf.z() - 5);
			for (Pos side : doorway.beside()) {
				double step = side.equals(leaf) ? Double.NaN : 0;
				assertEquals(step, Moves.step(g, side, doorway), "in from " + side + " with the leaf at " + leaf);
				assertEquals(step, Moves.step(g, doorway, side), "out to " + side + " with the leaf at " + leaf);
			}
		}
	}

	/** On soul sand the feet are below the door, and only the rest of the body is beside its leaf. */
	@Test
	void theLeafBarsAlsoAboveTheFeet() {
		grid.set(0, 0, 0, Cell.floor(0.875)).door(0, 1, 0, 1, 0).set(1, 0, 0, Cell.SOLID);
		assertEquals(List.of(), reached(new Pos(0, 0, 0)));
		grid.door(0, 1, 0, -1, 0);
		assertEquals(List.of(START.offset(1, 0, 0)), reached(new Pos(0, 0, 0)));
	}

	@Test
	void stepsUpIntoADoorwayButDoesNotDropIntoOne() {
		grid.set(1, 1, 0, Cell.SOLID).door(1, 2, 0, 0, 1);
		assertEquals(List.of(new Pos(1, 2, 0)), reached(START));
		grid.set(1, 1, 0, Cell.OPEN).set(1, 2, 0, Cell.OPEN).set(1, 3, 0, Cell.OPEN).set(1, -1, 0, Cell.SOLID).door(1, 0, 0, 0, 1);
		assertEquals(List.of(), reached(START), "it could land on the leaf");
		grid.set(1, 0, 0, Cell.OPEN).set(1, 1, 0, Cell.OPEN);
		assertEquals(List.of(new Pos(1, 0, 0)), reached(START), "without the door");
	}

	/** Such as from a slab, which is walked and not dropped. */
	@Test
	void stepsDownIntoADoorway() {
		grid.set(0, 1, 0, Cell.floor(0.5)).set(1, 0, 0, Cell.SOLID).door(1, 1, 0, 0, 1);
		assertEquals(List.of(new Pos(1, 1, 0)), reached(START));
		assertEquals(-0.5, Moves.step(grid, START, new Pos(1, 1, 0)));
	}

	@Test
	void aMoveTellsWhetherItLeadsIntoADoorway() {
		TestGrid g = TestGrid.flat(-1, 1, 0).door(1, 1, 0, 0, 1).set(0, 0, 1, Cell.floor(0.875)).door(0, 1, 1, 1, 0).set(-1, 0, 0, Cell.floor(0.875));
		assertEquals(List.of(new Pos(1, 1, 0), new Pos(0, 0, 1)), Moves.from(g, START).stream().filter(Moves.Move::intoDoorway).map(Moves.Move::to).toList(),
			"one on a full block and one on soul sand, but not the soul sand without a door");
	}

	@Test
	void whoIsNotHurtByFallsDropsAsDeepAsTheyLike() {
		grid.set(1, -40, 0, Cell.SOLID);
		assertEquals(List.of(), reached(START));
		grid.withoutFallDamage();
		assertEquals(List.of(new Pos(1, -39, 0)), reached(START));
		grid.set(1, -20, 0, Cell.HARMFUL);
		assertEquals(List.of(), reached(START), "not through a fire");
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

	/** 4.63 ticks at a walk and 15.4 at 0.3 of the speed. */
	@Test
	void acrossAHotFloorItTakesAsLongAsSneaking() {
		Place cold = Place.of(START, Cell.OPEN, Cell.SOLID);
		Place hot = Place.of(new Pos(1, 1, 0), Cell.OPEN, Cell.HOT);
		assertEquals(Moves.ticks(0), Moves.ticks(cold, cold, 0));
		assertEquals(Moves.ticks(0) / Body.SNEAKING_SPEED, Moves.ticks(hot, hot, 0), 0.01);
		assertEquals((Moves.ticks(cold, cold, 0) + Moves.ticks(hot, hot, 0)) / 2, Moves.ticks(cold, hot, 0), "half of the way");
		assertEquals(Moves.ticks(cold, hot, 0), Moves.ticks(hot, cold, 0));
		assertEquals(Moves.ticks(cold, hot, 0), Moves.from(grid.set(1, 0, 0, Cell.HOT), START).getFirst().ticks(), "that is what a route counts");
	}

	@Test
	void aStepDownFromAHotFloorCountsTheTimeToHeal() {
		Place cold = Place.of(START, Cell.OPEN, Cell.SOLID);
		Place hot = Place.of(START, Cell.OPEN, Cell.HOT);
		double half = Moves.ticks(hot, cold, 0) - Moves.ticks(0);
		assertEquals(Moves.ticks(-1) + half + 80, Moves.ticks(hot, cold, -1));
		assertEquals(Moves.ticks(-0.5) + half, Moves.ticks(hot, cold, -0.5), "they get down there without letting go of sneak");
		assertEquals(Moves.ticks(1) + half, Moves.ticks(hot, cold, 1), "up");
		assertEquals(Moves.ticks(-1) + half, Moves.ticks(cold, hot, -1), "down onto it");
	}

	@Test
	void whoHasNoHealthToSpareDoesNotStepDownFromAHotFloor() {
		grid.set(0, 0, 0, Cell.HOT).set(1, -1, 0, Cell.SOLID);
		assertEquals(List.of(new Pos(1, 0, 0)), reached(START));
		grid.withoutHealthToSpare();
		assertEquals(List.of(), reached(START));
		grid.set(1, 0, 0, Cell.HOT);
		assertEquals(List.of(new Pos(1, 1, 0)), reached(START), "on the same height");
		grid.set(0, 0, 0, Cell.SOLID).set(1, 0, 0, Cell.OPEN);
		assertEquals(List.of(new Pos(1, 0, 0)), reached(START), "from another floor");
	}

	/** Otherwise rounding would decide which of two routes that take equally long is found. */
	@Test
	void timesAddUpExactly() {
		double sum = 0;
		for (int i = 0; i < 300; i++) sum += Moves.ticks(0);
		assertEquals(300 * Moves.ticks(0), sum);
		assertEquals(Moves.ticks(1) + Moves.ticks(0) + Moves.ticks(-1), Moves.ticks(0) + Moves.ticks(-1) + Moves.ticks(1));
	}

	@Test
	void blocksUnderTheFeetHelpUpAWall() {
		grid.column(1, 1, 0, 2);
		assertEquals(List.of(), reached(START), "without a block");
		assertEquals(List.of(new Pos(1, 3, 0)), lifted(1));
		grid.column(1, 1, 0, 3);
		assertEquals(List.of(), lifted(1), "one is not enough");
		assertEquals(List.of(new Pos(1, 4, 0)), lifted(2));
		grid.column(1, 1, 0, 4);
		assertEquals(List.of(), lifted(2), "too high for two");
	}

	@Test
	void whereAJumpIsEnoughItTakesNoBlock() {
		grid.set(1, 1, 0, Cell.SOLID);
		List<Moves.Move> moves = Moves.from(new Lifted(grid, 2, TICKS), START);
		assertEquals(List.of(new Moves.Move(new Pos(1, 2, 0), 1, Moves.ticks(1))), moves);
	}

	/** On a slab on top of a wall the feet are in the slab. */
	@Test
	void howManyBlocksItTakesDependsOnTheHeightOfTheFeet() {
		grid.set(1, 1, 0, Cell.SOLID).set(1, 2, 0, Cell.floor(0.5));
		assertEquals(List.of(new Moves.Move(new Pos(1, 2, 0), 1.5, TICKS + Moves.ticks(0.5))), Moves.from(new Lifted(grid, 2, TICKS), START));
		grid.set(1, 2, 0, Cell.SOLID).set(1, 3, 0, Cell.floor(0.5));
		assertEquals(List.of(new Moves.Move(new Pos(1, 3, 0), 2.5, 2 * TICKS + Moves.ticks(0.5))), Moves.from(new Lifted(grid, 2, TICKS), START));
	}

	@Test
	void upAWallThereHasToBeRoomAboveBothPlaces() {
		grid.column(1, 1, 0, 2).set(0, 4, 0, Cell.SOLID);
		assertEquals(List.of(), lifted(2), "a ceiling over the foot");
		grid.set(0, 4, 0, Cell.OPEN).set(1, 4, 0, Cell.SOLID);
		assertEquals(List.of(), lifted(2), "one over the wall");
		grid.set(1, 4, 0, Cell.OPEN).door(1, 3, 0, 0, 1);
		assertEquals(List.of(), lifted(2), "a door on top of it");
	}

	@Test
	void underARoofItGoesBothWays() {
		grid.set(1, 0, 0, Cell.SOLID).set(1, 3, 0, Cell.SOLID);
		assertEquals(List.of(new Pos(1, 1, 0), new Pos(1, 4, 0)), lifted(2));
	}

	@Test
	void whereNoBlockCanBePlacedAWallIsOne() {
		grid.column(1, 1, 0, 2);
		assertEquals(List.of(), Moves.from(new Lifted(grid, 2, Double.POSITIVE_INFINITY), START));
	}

	private static final double TICKS = 50;

	/** For a player who has so many blocks to place under their feet, each of which takes that long. */
	private record Lifted(TestGrid world, int mostLift, double each) implements Grid {
		@Override
		public Cell cell(int x, int y, int z) {
			return world.cell(x, y, z);
		}

		@Override
		public double lift(Pos foot, int blocks) {
			return blocks * each;
		}
	}

	private List<Pos> lifted(int blocks) {
		return Moves.from(new Lifted(grid, blocks, TICKS), START).stream().map(Moves.Move::to).toList();
	}

	private List<Pos> reached(Pos from) {
		return Moves.from(grid, from).stream().map(Moves.Move::to).toList();
	}
}
