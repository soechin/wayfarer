package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.using.AnimalProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnimalProgressTest {
	private static final int PATIENCE = 60;

	private final AnimalProgress progress = new AnimalProgress(PATIENCE);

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
		for (int i = 0; i < PATIENCE; i++) assertEquals(State.CLICKING, progress.tick(false, false));
		assertEquals(State.BLOCKED, progress.tick(false, false));
	}

	@Test
	void itGoesOnWithAnotherUse() {
		progress.tick(false, false);
		assertEquals(0, progress.uses());
		assertEquals(State.DONE, progress.tick(true, true));
		assertEquals(1, progress.uses());
		// This tick has made the next click.
		assertEquals(State.WAITING, progress.tick(true, false));
		assertEquals(State.DONE, progress.tick(true, true));
		assertEquals(2, progress.uses());
	}

	@Test
	void theWaitsBeforeAllUsesCountTogether() {
		for (int i = 0; i < PATIENCE; i++) progress.tick(false, false);
		progress.tick(true, true);
		assertEquals(State.BLOCKED, progress.tick(false, false));
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int uses = 3;
		int ticks = 1;
		for (int i = 0; i < PATIENCE; i++, ticks++) progress.tick(false, false);
		// The last use is the one that nothing comes of.
		for (int use = 1; use < uses; use++, ticks++) {
			for (int i = 0; i < WaitLimits.REACTION; i++, ticks++) assertEquals(State.WAITING, progress.tick(true, false));
			assertEquals(State.DONE, progress.tick(true, true));
		}
		while (progress.tick(true, false) != State.GIVEN_UP) ticks++;
		assertEquals(AnimalProgress.maxTicks(PATIENCE, uses), ticks);
	}

	/** Clicks, and waits as long as it takes until the wait for the server is over. */
	private State nothingComesOfIt() {
		State state = progress.tick(true, false);
		while (state == State.WAITING) state = progress.tick(true, false);
		return state;
	}
}
