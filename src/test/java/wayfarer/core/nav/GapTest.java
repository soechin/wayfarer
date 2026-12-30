package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GapTest {
	private static final Pos BLOCK = new Pos(0, 1, 0);

	@Test
	void withoutADoorAllOfABlockIsFree() {
		for (Cell cell : List.of(Cell.OPEN, Cell.floor(0.5), Cell.stairs(1, 0))) assertEquals(Gap.WHOLE, Gap.of(cell), cell.toString());
	}

	@Test
	void theLeafOfADoorTakesThreeSixteenthsOfItsSide() {
		assertEquals(new Gap(0, 0, 0.8125, 1), Gap.of(Cell.doorway(1, 0)), "east");
		assertEquals(new Gap(0.1875, 0, 1, 1), Gap.of(Cell.doorway(-1, 0)), "west");
		assertEquals(new Gap(0, 0, 1, 0.8125), Gap.of(Cell.doorway(0, 1)), "south");
		assertEquals(new Gap(0, 0.1875, 1, 1), Gap.of(Cell.doorway(0, -1)), "north");
	}

	@Test
	void aLadderTakesAsMuchAsADoorAndVinesTakeNothing() {
		assertEquals(Gap.of(Cell.doorway(1, 0)), Gap.of(Cell.climbable(1, 0)));
		assertEquals(Gap.of(Cell.doorway(0, -1)), Gap.of(Cell.climbable(0, -1)));
		assertEquals(Gap.WHOLE, Gap.of(Cell.climbable(0, 0)));
		assertEquals(Gap.WHOLE, Gap.of(Cell.SCAFFOLDING));
	}

	@Test
	void onlyTheSideOfTheLeafIsNotOpen() {
		for (Pos leaf : BLOCK.beside()) {
			Gap gap = Gap.of(Cell.doorway(leaf.x(), leaf.z()));
			for (Pos side : BLOCK.beside()) assertEquals(!side.equals(leaf), gap.isOpenTo(side.x(), side.z()), "to " + side + ", leaf at " + leaf);
		}
	}

	@Test
	void theLeavesOfTwoDoorsTakeBothTheirParts() {
		Gap both = Gap.of(Cell.doorway(0, 1)).and(Gap.of(Cell.doorway(0, -1)));
		assertEquals(new Gap(0, 0.1875, 1, 0.8125), both);
		assertEquals(0.5, both.middleX());
		assertEquals(0.5, both.middleZ());
	}

	@Test
	void aPlaceHasTheGapAtAnyHeightOfTheBody() {
		TestGrid grid = new TestGrid(0, 0).set(0, 0, 0, Cell.floor(0.875)).door(0, 1, 0, 1, 0);
		assertEquals(0.40625, Gap.at(grid, BLOCK.down(1)).middleX(), "on soul sand below a door");
		assertEquals(Gap.WHOLE, Gap.at(grid, BLOCK), "no floor there");
	}
}
