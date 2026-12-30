package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;
import wayfarer.core.sailing.RowProgress.Next;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RowProgressTest {
	private final RowProgress progress = new RowProgress(0);

	private void assertTicks(Next expected, int ticks, double left) {
		for (int i = 0; i < ticks; i++) assertEquals(expected, progress.tick(left), "after " + i + " ticks");
	}

	@Test
	void rowsOnAsLongAsItGetsNearer() {
		for (double left = 20; left > 1; left -= 0.6) assertTicks(Next.ROW, 50, left);
	}

	/** Derived: 3 seconds without half a block. */
	@Test
	void looksForAnotherWayWhenItGetsNoNearer() {
		assertTicks(Next.ROW, 60, 100);
		assertEquals(Next.LOOK_AGAIN, progress.tick(99.6));
	}

	@Test
	void givesUpWhenThatHasNotHelpedEither() {
		assertTicks(Next.ROW, 60, 100);
		assertEquals(Next.LOOK_AGAIN, progress.tick(100));
		progress.changesTo(150);
		assertTicks(Next.ROW, 59, 150);
		assertEquals(Next.STUCK, progress.tick(150));
	}

	@Test
	void looksOnceMoreWhenItHasHelped() {
		assertTicks(Next.ROW, 60, 100);
		assertEquals(Next.LOOK_AGAIN, progress.tick(100));
		progress.changesTo(150);
		assertTicks(Next.ROW, 60, 149);
		assertEquals(Next.LOOK_AGAIN, progress.tick(149));
	}

	/** Otherwise it would look for a way in every tick. */
	@Test
	void looksOnlyOnceWhenTheBoatDoesNotGetBackOntoItsWay() {
		assertTicks(Next.ROW, 1, 100);
		assertTrue(progress.isOffTheWay());
		progress.changesTo(150);
		assertFalse(progress.isOffTheWay());
		assertTicks(Next.ROW, 59, 150);
		assertEquals(Next.STUCK, progress.tick(150));
		assertTicks(Next.ROW, 1, 149);
		assertTrue(progress.isOffTheWay(), "it has got on");
	}

	@Test
	void aLongerWayIsNoStepBack() {
		assertTicks(Next.ROW, 50, 10);
		progress.changesTo(100);
		assertTicks(Next.ROW, 50, 99);
	}

	/** Derived: 30 ticks. */
	@Test
	void whoGetsNoFartherDoesNotGetAwayEither() {
		assertTicks(Next.ROW, 30, 100);
		assertFalse(progress.isHeldUp());
		progress.tick(100);
		assertTrue(progress.isHeldUp());
		progress.tick(99);
		assertFalse(progress.isHeldUp());
	}

	/** Derived: 1780 ticks are left of the longest call for the way over the water. */
	@Test
	void endsOnTheWayInTimeToGetOutAndTakeTheBoatAlong() {
		RowProgress late = new RowProgress(1778);
		assertEquals(Next.ROW, late.tick(10));
		assertEquals(Next.ROW, late.tick(9));
		assertEquals(Next.TOO_LATE, late.tick(8));
	}
}
