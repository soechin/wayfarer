package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegionTest {
	private static final Pos START = new Pos(0, 1, 0);

	@Test
	void itHasEveryPlaceThatOneCanWalkTo() {
		TestGrid grid = TestGrid.flat(-1, 1, 0).column(1, 1, -1, 3);
		Region region = Region.around(grid, START, 100);
		assertEquals(8, region.ticks().size());
		assertTrue(region.whole());
		assertTrue(region.has(START));
		assertFalse(region.has(new Pos(1, 1, -1)), "in the wall");
		assertFalse(region.has(new Pos(1, 4, -1)), "on top of it");
	}

	@Test
	void theNearestComeFirst() {
		Region region = Region.around(TestGrid.flat(-2, 2, 0), START, 100);
		List<Double> ticks = List.copyOf(region.ticks().values());
		assertEquals(START, region.ticks().keySet().iterator().next());
		assertEquals(0, ticks.getFirst());
		assertEquals(ticks.stream().sorted().toList(), ticks);
	}

	@Test
	void itEndsAfterSoMany() {
		Region region = Region.around(TestGrid.flat(-9, 9, 0), START, 10);
		assertFalse(region.whole());
		assertTrue(region.has(new Pos(1, 1, 0)));
		assertFalse(region.has(new Pos(9, 1, 9)));
	}

	/** The search comes in from each side of it, which are four here. */
	@Test
	void aDoorwayIsOnePlace() {
		Pos doorway = new Pos(0, 1, 0);
		Region region = Region.around(TestGrid.flat(-1, 1, 0).door(0, 1, 0, 0, 0), new Pos(-1, 1, -1), 9);
		assertEquals(9, region.ticks().size());
		assertTrue(region.whole());
		assertEquals(2 * Moves.ticks(0), region.ticks().get(doorway));
	}

	@Test
	void nobodyGetsAnywhereFromWhereNobodyCanStand() {
		assertEquals(0, Region.around(TestGrid.flat(-1, 1, 0), START.up(3), 100).ticks().size());
	}
}
