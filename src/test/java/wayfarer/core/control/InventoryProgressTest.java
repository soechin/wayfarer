package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.InventoryProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InventoryProgressTest {
	private final InventoryProgress progress = new InventoryProgress();

	@Test
	void itIsDoneOnceTheServerHasMovedTheItems() {
		assertEquals(State.MOVING, progress.tick(false, false));
		assertEquals(State.WAITING, progress.tick(false, false));
		assertEquals(State.DONE, progress.tick(false, true));
	}

	@Test
	void nothingIsMovedWhileTheScreenIsOpen() {
		assertEquals(State.WAITING, progress.tick(true, false));
		assertEquals(State.MOVING, progress.tick(false, false));
	}

	@Test
	void aScreenThatOpensAfterwardsDoesNotMatter() {
		progress.tick(false, false);
		assertEquals(State.DONE, progress.tick(true, true));
	}

	@Test
	void aScreenThatStaysOpenEndsIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.WAITING, progress.tick(true, false));
		assertEquals(State.BLOCKED, progress.tick(true, false));
	}

	@Test
	void aServerThatDoesNotMoveThemEndsIt() {
		progress.tick(false, false);
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, progress.tick(false, false));
		assertEquals(State.UNCONFIRMED, progress.tick(false, false));
	}

	@Test
	void onceTheServerHasBeenAskedItMayBeDone() {
		progress.tick(true, false);
		assertEquals("dropping dirt", progress.soFar("dropping dirt"));
		progress.tick(false, false);
		assertEquals("dropping dirt, which may be done by now", progress.soFar("dropping dirt"));
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 1;
		for (int i = 0; i < WaitLimits.BLOCKED; i++, ticks++) progress.tick(true, false);
		while (progress.tick(false, false) != State.UNCONFIRMED) ticks++;
		assertEquals(InventoryProgress.MAX_TICKS, ticks);
	}
}
