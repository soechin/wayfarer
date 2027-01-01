package wayfarer.core.road;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CallProgressTest {
	private final CallProgress progress = new CallProgress(new CallTime(2, 4));

	@Test
	void itTakesItsTimeFromTheCall() {
		assertFalse(progress.tick());
		assertTrue(progress.hasTimeFor(3));
		progress.tick();
		assertFalse(progress.hasTimeFor(0));
		assertFalse(progress.tick());
		assertTrue(progress.tick());
	}

	@Test
	void itIsStuckWhenOneThingAfterAnotherGoesWrong() {
		for (int i = 1; i < RoadProgress.MAX_FAILURES; i++) progress.failed();
		progress.worked();
		for (int i = 1; i < RoadProgress.MAX_FAILURES; i++) progress.failed();
		assertFalse(progress.isStuck());
		progress.failed();
		assertTrue(progress.isStuck());
	}

	@Test
	void itWindsUpWhenSomethingHasHappened() {
		assertFalse(progress.windsUp());
		progress.windUp();
		assertTrue(progress.windsUp());
		assertFalse(progress.hasTimeFor(0));
	}
}
