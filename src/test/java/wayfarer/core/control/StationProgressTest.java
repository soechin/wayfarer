package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.StationProgress.Menu;
import wayfarer.core.control.StationProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StationProgressTest {
	private final StationProgress progress = new StationProgress();

	private State closed(boolean clicked) {
		return progress.tick(Menu.CLOSED, clicked, false, false);
	}

	private State open() {
		return progress.tick(Menu.OPEN, true, true, true);
	}

	@Test
	void theItemsAreMovedOnceTheBlockIsOpen() {
		assertEquals(State.OPENING, closed(false));
		assertEquals(State.WAITING, closed(true));
		assertEquals(State.WAITING, open());
		assertFalse(progress.looked());
		assertEquals(State.MOVING, open());
		assertTrue(progress.looked());
	}

	@Test
	void theServerGetsATickMoreThanItTookToOpenTheBlock() {
		for (int i = 0; i < 5; i++) assertEquals(State.WAITING, closed(true));
		open();
		open();
		for (int i = 0; i < 6; i++) assertEquals(State.WAITING, open());
		assertEquals(State.DONE, open());
	}

	@Test
	void theBlockWorksForAsLongAsItNeeds() {
		closed(true);
		open();
		open();
		for (int i = 0; i < 100; i++) assertEquals(State.WORKING, progress.tick(Menu.OPEN, true, false, true));
		for (int i = 0; i < 2; i++) assertEquals(State.WAITING, open());
		assertEquals(State.DONE, open());
	}

	@Test
	void aScreenThatIsClosedWhileTheBlockWorksEndsIt() {
		open();
		open();
		assertEquals(State.CLOSED, progress.tick(Menu.GONE, true, false, true));
	}

	@Test
	void whatTheServerPutsBackIsNotDone() {
		open();
		open();
		assertEquals(State.WAITING, open());
		assertEquals(State.TAKEN_BACK, progress.tick(Menu.OPEN, true, true, false));
	}

	@Test
	void aScreenThatIsClosedTooEarlyEndsIt() {
		open();
		assertEquals(State.CLOSED, progress.tick(Menu.GONE, true, true, true));
	}

	@Test
	void somethingInTheWayEndsIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.OPENING, closed(false));
		assertEquals(State.BLOCKED, closed(false));
	}

	@Test
	void aServerThatDoesNotAnswerEndsIt() {
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, closed(true));
		assertEquals(State.UNCONFIRMED, closed(true));
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 1;
		for (int i = 0; i < WaitLimits.BLOCKED; i++, ticks++) closed(false);
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++, ticks++) closed(true);
		while (open() != State.DONE) ticks++;
		assertEquals(StationProgress.MAX_TICKS, ticks);
	}
}
