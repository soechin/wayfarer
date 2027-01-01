package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoadProgressTest {
	private static final Pos ORIGIN = new Pos(10, 60, -10);

	private static final Pos TARGET = ORIGIN.offset(300, 0, 0);

	private final RoadProgress progress = new RoadProgress(ORIGIN, TARGET, _ -> false);

	@Test
	void beginsNothingNewOnceItsTimeIsUp() {
		for (int i = 1; i < RoadProgress.WORK_TICKS; i++) progress.tick();
		assertFalse(progress.isOver(ORIGIN));
		progress.tick();
		assertTrue(progress.isOver(ORIGIN));
	}

	@Test
	void whatIsGoingOnThenHasUntilTheLastTick() {
		for (int i = 1; i < RoadProgress.MAX_TICKS; i++) assertFalse(progress.tick());
		assertTrue(progress.tick());
	}

	@Test
	void isOverBeforeTheWayBackIsTooLongForAWalk() {
		assertFalse(progress.isOver(ORIGIN.offset(RoadProgress.MAX_DISTANCE, 0, 0)));
		assertTrue(progress.isOver(ORIGIN.offset(RoadProgress.MAX_DISTANCE, 0, 11)), "in a straight line");
		assertFalse(progress.isOver(ORIGIN.up(100)), "the height does not count");
	}

	@Test
	void aWayWasOpenWhenThePlayerHasWalkedAllOfItWithoutBuilding() {
		assertTrue(progress.wasOpen(TARGET, false));
		assertFalse(progress.wasOpen(TARGET, true), "something was dug or placed");
		assertFalse(progress.wasOpen(TARGET.offset(-1, 0, 0), false), "only a part of the way");
		assertFalse(new RoadProgress(ORIGIN, ORIGIN, _ -> false).wasOpen(ORIGIN, false), "the player was there already");
	}

	@Test
	void isStuckWhenSeveralThingsWentWrong() {
		for (int i = 1; i < RoadProgress.MAX_FAILURES; i++) progress.failed();
		assertFalse(progress.isStuck());
		progress.failed();
		assertTrue(progress.isStuck());
	}

	@Test
	void onlyGettingNearerThanEverMakesUpForWhatWentWrong() {
		progress.at(ORIGIN.offset(5, 0, 0));
		for (int i = 0; i < RoadProgress.MAX_FAILURES; i++) progress.failed();
		progress.at(ORIGIN);
		progress.at(ORIGIN.offset(5, 0, 0));
		assertTrue(progress.isStuck(), "back where it was before");
		progress.at(ORIGIN.offset(6, 0, 0));
		assertFalse(progress.isStuck());
		assertEquals(294, progress.trip().closest());
	}

	@Test
	void theRoadCanEndNearTheTarget() {
		Pos near = TARGET.offset(-2, 0, 0);
		progress.endAt(near, ORIGIN.offset(290, 0, 0));
		assertEquals(near, progress.trip().target());
		assertEquals(8, progress.trip().closest());
		assertEquals(ORIGIN, progress.trip().origin(), "the way back is as long as before");
		assertFalse(progress.trip().near().test(near), "another place would only be farther from the target");
	}

	@Test
	void isOverWhenSomethingHasHappened() {
		assertFalse(progress.windsUp());
		assertFalse(progress.isOver(ORIGIN));
		progress.windUp();
		assertTrue(progress.windsUp());
		assertTrue(progress.isOver(ORIGIN));
	}
}
