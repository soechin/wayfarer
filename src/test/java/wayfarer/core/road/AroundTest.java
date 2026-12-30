package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AroundTest {
	private static final Pos MIDDLE = new Pos(10, 1, 0);

	@Test
	void theWalkEndsAtTheFirstPlaceThatFits() {
		PathFinder.Result route = PathFinder.search(TestGrid.flat(-20, 20, 0), new Pos(7, 1, 0), new Around(MIDDLE, 1, p -> p.x() >= 9), PathFinder.MAX_VISITED);
		assertEquals(List.of(new Pos(8, 1, 0), new Pos(9, 1, 0)), route.steps());
	}

	@Test
	void withoutAPlaceThatFitsTheNearestIsTold() {
		PathFinder.Result route = PathFinder.search(TestGrid.flat(-20, 20, 0), new Pos(7, 1, 0), new Around(MIDDLE, 1, _ -> false), PathFinder.MAX_VISITED);
		assertEquals(MIDDLE, route.nearest());
	}

	@Test
	void theWayThatIsLeftIsNeverTakenForLongerThanItIs() {
		Around around = new Around(MIDDLE, 4, _ -> true);
		assertEquals(6 * Moves.ticks(0), around.estimate(new Pos(0, 1, 0)));
		assertEquals(0, around.estimate(new Pos(8, 1, 0)));
		assertEquals(5, around.distance(new Pos(10, 4, 4)));
		assertTrue(around.reachedAt(new Pos(0, 1, 0)));
	}

	@Test
	void ofSeveralThingsTheNearestCounts() {
		Around around = new Around(List.of(MIDDLE, new Pos(-10, 1, 0)), 4, _ -> true);
		assertEquals(3 * Moves.ticks(0), around.estimate(new Pos(-3, 1, 0)));
		assertEquals(3 * Moves.ticks(0), around.estimate(new Pos(3, 1, 0)));
		assertEquals(7, around.distance(new Pos(-3, 1, 0)));
	}
}
