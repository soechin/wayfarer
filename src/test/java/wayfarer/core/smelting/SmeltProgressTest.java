package wayfarer.core.smelting;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.smelting.SmeltProgress.Menu;
import wayfarer.core.smelting.SmeltProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SmeltProgressTest {
	private final SmeltProgress progress = new SmeltProgress();

	private State closed(boolean clicked) {
		return progress.tick(Menu.CLOSED, clicked, false);
	}

	private State open() {
		return progress.tick(Menu.OPEN, true, true);
	}

	@Test
	void theItemsAreMovedOnceTheFurnaceIsOpen() {
		assertEquals(State.OPENING, closed(false));
		assertEquals(State.WAITING, closed(true));
		assertEquals(State.WAITING, open());
		assertFalse(progress.looked());
		assertEquals(State.MOVING, open());
		assertTrue(progress.looked());
	}

	@Test
	void theServerGetsATickMoreThanItTookToOpenTheFurnace() {
		for (int i = 0; i < 5; i++) assertEquals(State.WAITING, closed(true));
		open();
		open();
		for (int i = 0; i < 6; i++) assertEquals(State.WAITING, open());
		assertEquals(State.DONE, open());
	}

	@Test
	void whatTheServerPutsBackIsNotDone() {
		open();
		open();
		assertEquals(State.WAITING, open());
		assertEquals(State.TAKEN_BACK, progress.tick(Menu.OPEN, true, false));
	}

	@Test
	void aFurnaceThatIsClosedTooEarlyEndsIt() {
		open();
		assertEquals(State.CLOSED, progress.tick(Menu.GONE, true, true));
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
		assertEquals(SmeltProgress.MAX_TICKS, ticks);
	}
}
