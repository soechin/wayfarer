package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.RoadProgress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkProgressTest {
	private static final Pos HERE = new Pos(10, 64, -5);
	private final WorkProgress progress = new WorkProgress();

	private void pass(int ticks) {
		for (int i = 0; i < ticks; i++) progress.tick();
	}

	@Test
	void itGoesOnWhileNothingStopsIt() {
		assertNull(progress.stop(null));
	}

	@Test
	void theLastTickIsTold() {
		pass(WorkProgress.MAX_TICKS - 1);
		assertTrue(progress.tick());
		assertFalse(new WorkProgress().tick());
	}

	@Test
	void noBlockIsBegunLate() {
		pass(RoadProgress.WORK_TICKS - 1);
		assertNull(progress.stop(null));
		pass(1);
		assertEquals(Stop.TIME_UP, progress.stop(null));
	}

	@Test
	void whatWouldTakeTooLongEndsTheCall() {
		assertTrue(progress.hasTimeFor(WorkProgress.MAX_TICKS));
		assertNull(progress.stop(null));
		assertFalse(progress.hasTimeFor(WorkProgress.MAX_TICKS + 1));
		assertEquals(Stop.TIME_UP, progress.stop(null));
	}

	@Test
	void whatIsHalfDoneIsFinishedWhenTheTimeIsUp() {
		assertFalse(progress.hasTimeFor(WorkProgress.MAX_TICKS + 1));
		assertTrue(progress.hasTimeToFinish(WorkProgress.MAX_TICKS));
		progress.tick();
		assertFalse(progress.hasTimeToFinish(WorkProgress.MAX_TICKS));
	}

	@Test
	void severalFailuresInARowEndIt() {
		fail(RoadProgress.MAX_FAILURES - 1);
		assertNull(progress.stop(null));
		fail(1);
		assertEquals(Stop.STUCK, progress.stop(null));
	}

	@Test
	void aBlockThatWorksMakesUpForThem() {
		fail(RoadProgress.MAX_FAILURES - 1);
		progress.worked();
		fail(RoadProgress.MAX_FAILURES - 1);
		assertNull(progress.stop(null));
	}

	@Test
	void failuresFarApartAreNoRow() {
		int away = (int) WorkProgress.NEAR;
		for (int i = 0; i < 9; i++) progress.failed(HERE.offset(i % 2 * (away + 1), 0, 0));
		assertNull(progress.stop(null));
		for (int i = 0; i < 9; i++) progress.failed(HERE.offset(0, i % 2 * (away + 1), 0));
		assertNull(progress.stop(null));
		for (int i = 0; i < RoadProgress.MAX_FAILURES; i++) progress.failed(HERE.offset(0, 0, 50 + i * away));
		assertEquals(Stop.STUCK, progress.stop(null));
	}

	@Test
	void whatStopsOnlyThisWorkIsToldFirst() {
		assertEquals(Stop.NO_BLOCKS, progress.stop(Stop.NO_BLOCKS));
		fail(RoadProgress.MAX_FAILURES);
		pass(RoadProgress.WORK_TICKS);
		assertEquals(Stop.NO_BLOCKS, progress.stop(Stop.NO_BLOCKS));
		assertEquals(Stop.STUCK, progress.stop(null));
	}

	@Test
	void aPostponedPlaceComesAgainLater() {
		assertTrue(progress.isDue(HERE));
		assertTrue(progress.postpone(HERE));
		assertFalse(progress.isDue(HERE));
		assertTrue(progress.isDue(HERE.up(1)));
		pass(WorkProgress.LATER - 1);
		assertFalse(progress.isDue(HERE));
		pass(1);
		assertTrue(progress.isDue(HERE));
	}

	@Test
	void aPlaceIsPostponedOnlySoOftenAndThatIsNoFailure() {
		for (int i = 1; i < WorkProgress.MAX_TRIES; i++) assertTrue(progress.postpone(HERE));
		assertFalse(progress.postpone(HERE));
		assertTrue(progress.postpone(HERE.up(1)));
		assertNull(progress.stop(null));
	}

	private void fail(int times) {
		for (int i = 0; i < times; i++) progress.failed(HERE);
	}

	@Test
	void whenSomethingHasHappenedWhatIsHalfDoneIsFinished() {
		progress.windUp();
		assertEquals(Stop.EVENT, progress.stop(null));
		assertTrue(progress.hasTimeToFinish(WorkProgress.MAX_TICKS));
	}
}
