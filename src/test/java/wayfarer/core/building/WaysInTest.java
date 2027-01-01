package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaysInTest {
	private static final Pos SOUTH = new Pos(0, 1, 4);
	private static final Pos NORTH = new Pos(0, 1, -4);
	private static final List<Pos> GAP = List.of(new Pos(0, 1, 0), new Pos(0, 2, 0));
	private static final Map<Pos, Cell> CLOSED = Map.of(GAP.getFirst(), Cell.SOLID, GAP.getLast(), Cell.SOLID);

	/** A wall from one end of the world to the other that is too high for a pillar, with one gap. */
	private static TestGrid wall() {
		TestGrid grid = TestGrid.flat(-5, 5, 0);
		for (int x = -5; x <= 5; x++) grid.column(x, x == 0 ? 3 : 1, 0, x == 0 ? 6 : 8);
		return grid;
	}

	private static Places look(WaysIn ways, Grid world, Set<Pos> from) {
		return ways.look(new Scene(ReachTest.BOX, 2, (_, _) -> 0, world, Grid::remembered, Set::of), world, 9, GAP, from);
	}

	@Test
	void theyAreTheSamePlacesWhichChangeWithTheWorld() {
		WaysIn ways = new WaysIn();
		Places places = look(ways, wall(), Set.of(SOUTH));
		assertTrue(places.has(SOUTH) && places.has(NORTH));
		Grid closed = wall().with(CLOSED);
		GAP.forEach(ways::changed);
		assertSame(places, look(ways, closed, Set.of(SOUTH)));
		assertTrue(places.has(SOUTH));
		assertFalse(places.has(NORTH));
		assertSame(places, look(ways, closed, Set.of(NORTH)));
		assertTrue(places.has(NORTH), "where they begin now");
		assertFalse(places.has(SOUTH), "where they do not begin any more");
		assertSame(places, look(ways, closed, Set.of(NORTH)));
		assertTrue(places.has(NORTH), "nothing has changed");
	}

	@Test
	void aRoofBehindAClosedGapIsOverAClosedRoom() {
		TestGrid world = wall().set(NORTH.x(), NORTH.y() + 2, NORTH.z(), Cell.SOLID);
		WaysIn ways = new WaysIn();
		look(ways, world.with(CLOSED), Set.of(SOUTH));
		assertEquals(Set.of(NORTH), ReachTest.all(ways.closed(GAP)));
		GAP.forEach(ways::changed);
		look(ways, world, Set.of(SOUTH));
		assertEquals(Set.of(), ReachTest.all(ways.closed(GAP)));
	}

	@Test
	void withHigherPillarsTheyAreLookedForAnew() {
		Grid post = TestGrid.flat(-5, 5, 0).column(0, 1, 0, 3);
		Pos top = new Pos(0, 4, 0);
		WaysIn ways = new WaysIn();
		for (int wayUp : List.of(0, 2, 0)) {
			Places places = ways.look(new Scene(ReachTest.BOX, wayUp, (_, _) -> 0, post, Grid::remembered, Set::of), post, 9, List.of(top.down(1)), Set.of(SOUTH));
			assertEquals(wayUp == 2, places.has(top), "over " + wayUp);
		}
	}

	@Test
	void whatComesIsAskedForWithoutWaitingForIt() {
		WaysIn ways = new WaysIn();
		Places places = look(ways, wall(), Set.of(SOUTH));
		Grid closed = wall().with(CLOSED);
		Places then = ways.with(new Scene(ReachTest.BOX, 2, (_, _) -> 0, wall(), Grid::remembered, Set::of), closed, GAP);
		assertFalse(then.has(NORTH));
		assertTrue(then.has(SOUTH) && places.has(NORTH));
	}

	@Test
	void whatIsReachedOverAPillarStaysSoWhenAWayIsClosed() {
		Grid world = wall().column(3, 1, 2, 3);
		Pos top = new Pos(3, 4, 2);
		Scene scene = new Scene(ReachTest.BOX, 2, (_, _) -> 0, world, Grid::remembered, Set::of);
		WaysIn ways = new WaysIn();
		assertTrue(ways.look(scene, world, 9, List.of(top.down(1)), Set.of(SOUTH)).has(top));
		Places then = ways.with(scene, world.with(CLOSED), GAP);
		assertFalse(then.has(NORTH));
		assertTrue(then.has(top));
	}
}
