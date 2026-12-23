package wayfarer.core.equipping;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.equipping.EquipProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EquipProgressTest {
	private final EquipProgress progress = new EquipProgress();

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
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 1;
		for (int i = 0; i < WaitLimits.BLOCKED; i++, ticks++) progress.tick(true, false);
		while (progress.tick(false, false) != State.UNCONFIRMED) ticks++;
		assertEquals(EquipProgress.MAX_TICKS, ticks);
	}
}
