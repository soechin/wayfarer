package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaterTest {
	private static Water of(Cell at, Cell above, Cell head) {
		return Water.of(at, true, above, false, head);
	}

	@Test
	void stillWaterUnderTheSkyCarriesABoat() {
		assertEquals(Water.OPEN, of(Cell.WATER, Cell.OPEN, Cell.OPEN));
		assertTrue(Water.OPEN.carries());
	}

	@Test
	void aBoatGetsThroughLilyPads() {
		assertEquals(Water.LILY_PADS, Water.of(Cell.WATER, true, Cell.SOLID, true, Cell.OPEN));
		assertTrue(Water.LILY_PADS.carries());
	}

	@Test
	void landAndWhatIsBuiltStopsIt() {
		for (Cell cell : new Cell[] {Cell.SOLID, Cell.of("stone_slab", false, false, 0.5), Cell.stairs(1, 0), Cell.of("farmland", false, false, 0.9375), Cell.doorway(1, 0), Cell.AVOID}) {
			assertEquals(Water.WALL, of(cell, Cell.OPEN, Cell.OPEN), cell + " beside the water");
			assertEquals(Water.WALL, of(Cell.WATER, cell, Cell.OPEN), cell + " on the water");
		}
		assertFalse(Water.WALL.carries());
	}

	@Test
	void nobodyRowsWhereTheirHeadHits() {
		assertEquals(Water.NEVER, of(Cell.WATER, Cell.OPEN, Cell.SOLID));
		assertEquals(Water.NEVER, Water.of(Cell.WATER, true, Cell.SOLID, true, Cell.SOLID), "over a lily pad");
		assertFalse(Water.NEVER.carries());
	}

	@Test
	void whatFlowsOrThrowsItUpOrIsNoWaterIsNoPlaceForIt() {
		assertEquals(Water.NEVER, Water.of(Cell.WATER, false, Cell.OPEN, false, Cell.OPEN), "a current");
		assertEquals(Water.NEVER, Water.of(Cell.WATERFALL, false, Cell.OPEN, false, Cell.OPEN), "a fall");
		assertEquals(Water.NEVER, of(Cell.BUBBLES, Cell.OPEN, Cell.OPEN), "a bubble column");
		assertEquals(Water.NEVER, of(Cell.OPEN, Cell.OPEN, Cell.OPEN), "an edge that it would fall over");
		assertEquals(Water.NEVER, of(Cell.WATER, Cell.WATER, Cell.OPEN), "under the surface");
	}

	@Test
	void nobodyKnowsWhatIsNotLoaded() {
		assertEquals(Water.UNKNOWN, of(Cell.UNLOADED, Cell.UNLOADED, Cell.UNLOADED));
		assertFalse(Water.UNKNOWN.carries());
	}
}
