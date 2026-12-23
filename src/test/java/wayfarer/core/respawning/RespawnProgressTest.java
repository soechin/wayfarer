package wayfarer.core.respawning;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.respawning.RespawnProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RespawnProgressTest {
	private final RespawnProgress progress = new RespawnProgress();

	private State dead() {
		return progress.tick(false, true);
	}

	/** Alive again, while the world is still loading. */
	private State loading() {
		return progress.tick(true, false);
	}

	private State loaded() {
		return progress.tick(true, true);
	}

	@Test
	void theServerIsAskedOnceAndTheWorldLoadsBeforeThePlayerGoesOn() {
		assertEquals(State.ASKING, dead());
		assertEquals(State.WAITING, dead());
		assertEquals(State.WAITING, loading());
		assertEquals(State.DONE, loaded());
	}

	@Test
	void nobodyIsAskedWhenThePlayerIsAliveAlready() {
		assertEquals(State.DONE, loaded());
	}

	@Test
	void aServerThatDoesNotAnswerEndsIt() {
		dead();
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, dead());
		assertEquals(State.UNCONFIRMED, dead());
	}

	@Test
	void dyingAgainWhileTheWorldLoadsEndsIt() {
		dead();
		loading();
		assertEquals(State.DIED_AGAIN, dead());
	}

	@Test
	void aWorldThatDoesNotLoadEndsIt() {
		dead();
		for (int i = 0; i < RespawnProgress.LOADING; i++) assertEquals(State.WAITING, loading());
		assertEquals(State.NOT_LOADED, loading());
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 1;
		dead();
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++, ticks++) dead();
		State state;
		do {
			state = loading();
			ticks++;
		} while (state == State.WAITING);
		assertEquals(RespawnProgress.MAX_TICKS, ticks);
	}
}
