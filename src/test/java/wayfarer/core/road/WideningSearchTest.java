package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Pos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WideningSearchTest {
	private static final Pos START = new Pos(0, 1, 0);
	private static final Pos TARGET = new Pos(6, 1, 0);
	/** Enough places for one corridor. */
	private static final int ALL = RoadSearch.MAX_VISITED + 1;

	/** Flat ground with a wall in the way that only the widest corridor leads around. */
	private final TestGround ground = TestGround.flat(20).fill(new Pos(2, 1, -10), new Pos(2, 3, 10), TestGround.PLANKS);

	@Test
	void looksFartherToTheSideOnlyWithoutAWay() {
		assertTrue(search(TestGround.flat(20)).advance(ALL).found(), "straight on");
		WideningSearch search = search(ground);
		assertNull(search.advance(ALL));
		assertNull(search.advance(ALL));
		assertTrue(search.advance(ALL).found());
	}

	@Test
	void withoutAnyWayItAnswersForTheWidestCorridor() {
		WideningSearch search = search(ground.fill(TARGET.offset(-1, 0, -1), TARGET.offset(1, 2, 1), TestGround.PLANKS));
		assertNull(search.advance(ALL));
		assertNull(search.advance(ALL));
		assertEquals(2, Goal.at(TARGET).distance(search.advance(ALL).nearest()), "beyond the wall");
	}

	@Test
	void doesNotMoveOnToTheNextBeforeOneIsDone() {
		WideningSearch search = search(TestGround.flat(20));
		assertNull(search.advance(1));
		assertEquals(search(TestGround.flat(20)).advance(ALL), search.advance(ALL));
	}

	private static WideningSearch search(TestGround ground) {
		return new WideningSearch(ground, Trip.begin(START, TARGET), null, START);
	}
}
