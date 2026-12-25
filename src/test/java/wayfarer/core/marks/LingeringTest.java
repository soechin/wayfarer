package wayfarer.core.marks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LingeringTest {
	private final Lingering<String> marks = new Lingering<>();

	@Test
	void whatIsThereForAMomentStaysForAWhile() {
		assertNull(marks.show(null), "nothing yet");
		assertEquals("a", marks.show("a"));
		for (int tick = 1; tick < Lingering.LEAST_TICKS; tick++) assertEquals("a", marks.show(null), "tick " + tick);
		assertNull(marks.show(null));
	}

	@Test
	void whatIsThereForLongerGoesAtOnce() {
		for (int tick = 0; tick < Lingering.LEAST_TICKS; tick++) assertEquals("a", marks.show("a"));
		assertNull(marks.show(null));
	}

	@Test
	void somethingNewIsShownAtOnceAndHasItsOwnTime() {
		for (int tick = 0; tick < Lingering.LEAST_TICKS; tick++) marks.show("a");
		marks.show(null);
		assertEquals("b", marks.show("b"));
		assertEquals("b", marks.show(null));
		assertEquals("c", marks.show("c"));
		for (int tick = 1; tick < Lingering.LEAST_TICKS; tick++) assertEquals("c", marks.show(null), "tick " + tick);
		assertNull(marks.show(null));
	}

	@Test
	void afterClearingNothingStays() {
		marks.show("a");
		marks.clear();
		assertNull(marks.show(null));
		assertEquals("b", marks.show("b"));
	}
}
