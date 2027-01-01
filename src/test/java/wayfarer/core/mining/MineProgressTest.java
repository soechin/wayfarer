package wayfarer.core.mining;

import org.junit.jupiter.api.Test;
import wayfarer.core.breaking.ToolChoice.Outcome;
import wayfarer.core.road.RoadProgress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MineProgressTest {
	private final MineProgress progress = new MineProgress();

	private void pass(int ticks) {
		for (int i = 0; i < ticks; i++) progress.tick();
	}

	@Test
	void itGoesOnWhileThereIsATimeAToolAndRoom() {
		assertNull(progress.stop(Outcome.DROPS, true));
	}

	@Test
	void theLastTickIsTold() {
		pass(MineProgress.MAX_TICKS - 1);
		assertTrue(progress.tick());
		assertFalse(new MineProgress().tick());
	}

	@Test
	void noBlockIsBegunLate() {
		pass(MineProgress.LAST_BLOCK - 1);
		assertNull(progress.stop(Outcome.DROPS, true));
		pass(1);
		assertEquals(Stop.TIME_UP, progress.stop(Outcome.DROPS, true));
	}

	@Test
	void aBlockThatWouldTakeTooLongEndsTheCall() {
		pass(MineProgress.LAST_BLOCK - 1);
		int left = MineProgress.MAX_TICKS - MineProgress.LAST_BLOCK + 1;
		assertTrue(progress.hasTimeFor(left));
		assertFalse(progress.hasTimeFor(left + 1));
		assertEquals(Stop.TIME_UP, progress.stop(Outcome.DROPS, true));
	}

	@Test
	void itStopsWithoutAToolThatMakesItDrop() {
		assertEquals(Stop.NO_TOOL, progress.stop(Outcome.NO_DROP, true));
	}

	@Test
	void itStopsBeforeAGoodToolBreaks() {
		assertEquals(Stop.TOOL_WEARS_OUT, progress.stop(Outcome.WEARS_OUT, true));
	}

	@Test
	void itStopsWithoutRoom() {
		assertEquals(Stop.INVENTORY_FULL, progress.stop(Outcome.DROPS, false));
	}

	@Test
	void itStopsWhenOneThingAfterAnotherGoesWrong() {
		for (int i = 1; i < RoadProgress.MAX_FAILURES; i++) progress.failed();
		assertNull(progress.stop(Outcome.DROPS, true));
		progress.worked();
		for (int i = 1; i < RoadProgress.MAX_FAILURES; i++) progress.failed();
		assertNull(progress.stop(Outcome.DROPS, true));
		assertFalse(progress.isStuck());
		progress.failed();
		assertTrue(progress.isStuck());
		assertEquals(Stop.STUCK, progress.stop(Outcome.DROPS, true));
	}

	@Test
	void whenSomethingHasHappenedNoFurtherBlockIsBegun() {
		progress.windUp();
		assertEquals(Stop.EVENT, progress.stop(Outcome.DROPS, true));
	}
}
