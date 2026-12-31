package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AreaTest {
	private static final Pos START = new Pos(0, 1, 0);
	private static final Cell FARMLAND = Cell.of("farmland", false, false, 0.9375);

	private static Set<Pos> places(Grid grid, Pos start) {
		return Region.around(grid.andBack(), start, Integer.MAX_VALUE).ticks().keySet();
	}

	@Test
	void aBlockOnTheGroundTakesOnePlaceAndBringsAnother() {
		Grid grid = TestGrid.flat(-3, 3, 0);
		Area area = Area.around(grid.andBack(), START);
		Grid then = grid.with(Map.of(new Pos(1, 1, 1), Cell.SOLID));
		assertTrue(area.change(then.andBack(), List.of(new Pos(1, 1, 1))));
		assertFalse(area.places().contains(new Pos(1, 1, 1)));
		assertTrue(area.places().contains(new Pos(1, 2, 1)));
		assertEquals(places(then, START), area.places());
	}

	@Test
	void whatIsFarAwayChangesNothing() {
		Grid grid = TestGrid.flat(-3, 3, 0);
		Area area = Area.around(grid.andBack(), START);
		assertTrue(area.change(grid.andBack(), List.of(new Pos(0, 9, 0))));
		assertEquals(49, area.places().size());
	}

	@Test
	void theLastGapInAWallPartsIt() {
		Grid grid = TestGrid.flat(-3, 3, 0);
		for (int z = -3; z <= 3; z++) if (z != 0) grid = grid.with(Map.of(new Pos(0, 1, z), Cell.SOLID, new Pos(0, 2, z), Cell.SOLID));
		Area area = Area.around(grid.andBack(), START);
		assertEquals(43, area.places().size());
		assertFalse(area.change(grid.with(Map.of(START, Cell.SOLID, START.up(1), Cell.SOLID)).andBack(), List.of(START, START.up(1))));
	}

	@Test
	void whereNothingIsLeftAroundItItIsLookedForAnew() {
		Grid grid = TestGrid.flat(0, 0, 0);
		assertFalse(Area.around(grid.andBack(), START).change(grid.with(Map.of(START.up(1), Cell.SOLID)).andBack(), List.of(START.up(1))));
	}

	@Test
	void besideWaterItIsLookedForAnew() {
		Pos wet = new Pos(2, 0, 0);
		Grid grid = TestGrid.flat(-3, 3, 0).with(Map.of(wet, Cell.WATER));
		Area area = Area.around(grid.andBack(), START);
		assertFalse(area.change(grid.andBack(), List.of(new Pos(1, 1, 0))));
		assertTrue(area.change(grid.andBack(), List.of(wet.up(9))), "far above it");
		// A block goes that held the water back.
		Grid open = grid.with(Map.of(new Pos(1, 1, 0), Cell.SOLID));
		assertFalse(Area.around(open.andBack(), START).change(grid.andBack(), List.of(new Pos(1, 1, 0))));
	}

	@Test
	void nobodyStandsInTheAir() {
		assertTrue(Area.around(TestGrid.flat(-1, 1, 0).andBack(), START.up(5)).places().isEmpty());
	}

	/** A field in a corner of the ground, and beside it a block from which nobody jumps down onto it. They walk there along the other side, until a block is over that. */
	@Test
	void whereNoStepLeadsBackItIsLookedForAnew() {
		Pos high = new Pos(0, 2, 0);
		Pos field = new Pos(1, 0, 0);
		Grid grid = TestGrid.flat(0, 1, 0).set(0, 1, 0, Cell.SOLID).set(0, 1, 1, Cell.SOLID).set(1, 0, 0, FARMLAND);
		Area area = Area.around(grid.andBack(), high);
		assertTrue(area.places().contains(field));
		Pos over = new Pos(1, 2, 1);
		Grid then = grid.with(Map.of(over, Cell.SOLID));
		assertTrue(places(then, field).contains(high));
		assertFalse(places(then, high).contains(field));
		assertFalse(area.change(then.andBack(), List.of(over)));
	}

	/** The same with fields, as long as one can stand where the first look began. */
	@Test
	void withFieldsItIsWhatALookFromTheSamePlaceFinds() {
		int kept = 0;
		Random random = new Random(5);
		for (int world = 0; world < 100; world++) {
			Map<Pos, Cell> built = new HashMap<>();
			Area area = Area.around(TestGrid.flat(-3, 3, 0).andBack(), START);
			for (int turn = 0; turn < 60; turn++) {
				Pos at = new Pos(random.nextInt(7) - 3, random.nextInt(4), random.nextInt(7) - 3);
				built.put(at, at.y() == 0 ? FARMLAND : List.of(Cell.SOLID, Cell.SOLID, Cell.OPEN).get(random.nextInt(3)));
				Grid grid = TestGrid.flat(-3, 3, 0).with(built);
				boolean isOne = area.change(grid.andBack(), List.of(at));
				if (!grid.standable(START)) break;
				if (isOne) {
					assertEquals(places(grid, START), area.places(), "world " + world + ", turn " + turn);
					kept++;
				} else area = Area.around(grid.andBack(), START);
			}
		}
		assertTrue(kept > 1_500, "only " + kept);
	}

	/** Whatever is built, and dug, it is the same as when all of it is looked for anew. */
	@Test
	void itIsWhatALookAllAroundFinds() {
		int kept = 0;
		for (int seed = 0; seed < 300; seed++) {
			Random random = new Random(seed);
			Map<Pos, Cell> built = new HashMap<>();
			Area area = Area.around(TestGrid.flat(-4, 4, 0).andBack(), START);
			for (int turn = 0; turn < 60; turn++) {
				Set<Pos> changed = new HashSet<>();
				for (int more = random.nextInt(3); more >= 0; more--) {
					Pos at = new Pos(random.nextInt(9) - 4, 1 + random.nextInt(5), random.nextInt(9) - 4);
					built.put(at, List.of(Cell.SOLID, Cell.SOLID, Cell.floor(0.5), Cell.OPEN).get(random.nextInt(4)));
					changed.add(at);
				}
				Grid grid = TestGrid.flat(-4, 4, 0).with(built);
				boolean isOne = area.change(grid.andBack(), changed);
				if (isOne) {
					assertFalse(area.places().isEmpty());
					assertEquals(places(grid, area.places().iterator().next()), area.places(), "seed " + seed + ", turn " + turn);
					kept++;
				} else {
					Pos start = places(grid, new Pos(random.nextInt(9) - 4, 1, random.nextInt(9) - 4)).stream().findFirst().orElse(null);
					if (start == null) break;
					area = Area.around(grid.andBack(), start);
				}
			}
		}
		assertTrue(kept > 5_000, "only " + kept);
	}
}
