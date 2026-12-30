package wayfarer.core.control;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThinkingTest {
	private long now;
	private final Thinking thinking = new Thinking(() -> now);

	@Test
	void aCallLongAfterTheLastAnswerComesAfterAThought() {
		thinking.begins();
		thinking.ends();
		now += Thinking.PAUSE_MS;
		assertTrue(thinking.begins());
	}

	@Test
	void aCallRightAfterTheLastAnswerWasSentBeforeIt() {
		thinking.begins();
		now += 10 * Thinking.PAUSE_MS;
		thinking.ends();
		now += Thinking.PAUSE_MS - 1;
		assertFalse(thinking.begins(), "however long the one before has taken");
	}

	@Test
	void aCallWhileAnotherRunsWasSentTogetherWithIt() {
		thinking.begins();
		now += Thinking.PAUSE_MS;
		assertFalse(thinking.begins());
		thinking.ends();
		now += Thinking.PAUSE_MS;
		assertFalse(thinking.begins(), "the first one still runs");
	}
}
