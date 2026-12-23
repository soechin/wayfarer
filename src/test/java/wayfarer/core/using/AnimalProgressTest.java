package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.using.AnimalProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnimalProgressTest {
	private final AnimalProgress progress = new AnimalProgress();

	@Test
	void itIsDoneOnceTheServerHasDoneIt() {
		assertEquals(State.CLICKING, progress.tick(false, false));
		assertEquals(State.WAITING, progress.tick(true, false));
		assertEquals(State.DONE, progress.tick(true, true));
	}

	@Test
	void theServerCanAnswerBeforeTheNextTick() {
		progress.tick(false, false);
		assertEquals(State.DONE, progress.tick(true, true));
	}

	@Test
	void anotherAnimalIsTriedWhenNothingComesOfIt() {
		progress.tick(false, false);
		assertEquals(State.NEXT, nothingComesOfIt());
		assertEquals(State.DONE, progress.tick(true, true));
	}

	@Test
	void onlySomeAnimalsAreTried() {
		progress.tick(false, false);
		for (int i = 1; i < AnimalProgress.MOST_ANIMALS; i++) assertEquals(State.NEXT, nothingComesOfIt());
		assertEquals(State.GIVEN_UP, nothingComesOfIt());
	}

	@Test
	void somethingThatStaysInTheWayEndsIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.CLICKING, progress.tick(false, false));
		assertEquals(State.BLOCKED, progress.tick(false, false));
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 1;
		for (int i = 0; i < WaitLimits.BLOCKED; i++, ticks++) progress.tick(false, false);
		while (progress.tick(true, false) != State.GIVEN_UP) ticks++;
		assertEquals(AnimalProgress.MAX_TICKS, ticks);
	}

	/** Clicks, and waits as long as it takes until the wait for the server is over. */
	private State nothingComesOfIt() {
		State state = progress.tick(true, false);
		while (state == State.WAITING) state = progress.tick(true, false);
		return state;
	}
}
