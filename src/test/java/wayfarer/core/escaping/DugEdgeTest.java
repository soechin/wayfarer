package wayfarer.core.escaping;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** In a pit of lava 3 blocks long, from west to east, with walls 3 blocks higher than the lava. */
class DugEdgeTest {
	private static final Pos HERE = new Pos(0, 0, 0);
	private static final Pos EAST = new Pos(1, 0, 0);
	private static final int STONE = 30;
	private final TestGrid pit = pit();
	/** The blocks that do not take as long as stone, or have to stay. */
	private final Map<Pos, Double> others = new HashMap<>();

	@Test
	void aWallIsDugForTheWholeBody() {
		assertFalse(PathFinder.ashore(pit, HERE).found());
		List<Pos> way = way(HERE);
		assertEquals(1, way.size(), "the nearest wall");
		Pos shore = way.getLast();
		assertEquals(1, shore.y(), "on the block as high as the lava");
		assertEquals(List.of(shore.up(1), shore), dug().blocks(HERE, way));
	}

	@Test
	void anEdgeOneBlockTooHighIsLowered() {
		pit.set(0, 2, 1, Cell.OPEN);
		assertEquals(List.of(new Pos(0, 1, 1)), dug().blocks(HERE, way(HERE)));
	}

	@Test
	void whatIsDugSoonerGoesFirst() {
		others.put(new Pos(2, 1, 0), 2.0);
		others.put(new Pos(2, 2, 0), 2.0);
		assertEquals(List.of(EAST, new Pos(2, 1, 0)), way(HERE));
	}

	@Test
	void whatElseHurtsStaysThere() {
		pit.hurting(EAST);
		assertTrue(dug().hurts(EAST));
		assertFalse(dug().hurts(HERE));
	}

	@Test
	void whatHasToStayIsAWall() {
		for (Pos side : List.of(new Pos(0, 1, 1), new Pos(0, 1, -1))) others.put(side, Double.NaN);
		assertEquals(EAST.x(), Math.abs(way(HERE).getFirst().x()), "from the next place");
	}

	@Test
	void aLowCeilingIsDugOverTheEdge() {
		pit.set(0, 2, 0, Cell.SOLID).set(-1, 2, 0, Cell.SOLID).set(1, 2, 0, Cell.SOLID);
		List<Pos> way = way(HERE);
		Pos shore = way.getLast();
		assertEquals(List.of(HERE.up(2), shore.up(1), shore), dug().blocks(HERE, way));
	}

	@Test
	void aCeilingRightAboveTheLavaIsDugOnTheWay() {
		for (int z : new int[] {-1, 1}) others.put(new Pos(0, 1, z), Double.NaN);
		others.put(new Pos(-1, 1, 0), Double.NaN);
		pit.set(-1, 1, 0, Cell.SOLID).set(1, 1, 0, Cell.SOLID);
		assertEquals(new Pos(1, 1, 0), dug().blocks(HERE, way(HERE)).getFirst());
	}

	@Test
	void whoeverIsAtTheBottomDigsAboveTheSurface() {
		Pos bottom = HERE.up(-1);
		pit.set(0, -1, 0, Cell.WATER);
		List<Pos> way = way(bottom);
		assertEquals(HERE, way.getFirst());
		assertEquals(2, dug().blocks(bottom, way).size());
		assertEquals(1, way.getLast().y());
	}

	@Test
	void nothingElseIsRoom() {
		Grid dug = dug();
		assertEquals(Cell.SOLID, dug.cell(0, 0, 1), "the floor of the shore");
		assertEquals(Cell.OPEN, dug.cell(0, 2, 1));
		assertEquals(Cell.SOLID, dug.cell(0, 3, 1), "above the body");
		assertEquals(Cell.UNLOADED, dug.cell(50, 1, 0));
		pit.set(1, 1, 0, Cell.WATER);
		assertTrue(dug.swims(new Pos(1, 1, 0)), "lava that flows from above");
	}

	private DugEdge dug() {
		return new DugEdge(pit, HERE, p -> others.getOrDefault(p, (double) STONE));
	}

	private List<Pos> way(Pos start) {
		PathFinder.Result way = PathFinder.ashore(new DugEdge(pit, start, p -> others.getOrDefault(p, (double) STONE)), start);
		assertTrue(way.found());
		return way.steps();
	}

	private static TestGrid pit() {
		TestGrid grid = TestGrid.flat(-5, 5, -1);
		for (int x = -5; x <= 5; x++) {
			for (int z = -5; z <= 5; z++) {
				boolean lava = z == 0 && Math.abs(x) <= 1;
				grid.column(x, 0, z, 4);
				if (!lava) continue;
				grid.set(x, 0, z, Cell.WATER);
				for (int y = 1; y <= 3; y++) grid.set(x, y, z, Cell.OPEN);
			}
		}
		return grid;
	}
}
