package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CellTest {
	@Test
	void fullBlocksAreSolidAndEmptyOnesOpen() {
		assertEquals(Cell.SOLID, Cell.of("stone", false, false, true));
		assertEquals(Cell.OPEN, Cell.of("air", false, true, false));
		assertEquals(Cell.OPEN, Cell.of("short_grass", false, true, false));
	}

	@Test
	void partialBlocksAndLiquidsAreAvoided() {
		assertEquals(Cell.AVOID, Cell.of("oak_slab", false, false, false));
		assertEquals(Cell.AVOID, Cell.of("water", true, true, false));
		assertEquals(Cell.AVOID, Cell.of("oak_stairs", true, false, false), "waterlogged");
	}

	@Test
	void hazardsAreAvoidedWhateverTheirShape() {
		assertEquals(Cell.AVOID, Cell.of("fire", false, true, false));
		assertEquals(Cell.AVOID, Cell.of("magma_block", false, false, true));
	}
}
