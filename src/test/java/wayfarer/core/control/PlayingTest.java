package wayfarer.core.control;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayingTest {
	private final Control control = new Control();
	private final Playing playing = control.playing();

	@Test
	void theAiIsNotThereBeforeItsFirstCall() {
		playing.tick(false);
		assertFalse(playing.goesOn());
	}

	@Test
	void aCallCountsBeforeTheNextTick() {
		control.admit("get_status");
		assertTrue(playing.goesOn());
	}

	@Test
	void afterACallItMayThinkForAWhile() {
		control.admit("get_status");
		thinks(Playing.LONGEST_THOUGHT);
		assertTrue(playing.goesOn());
		playing.tick(false);
		assertFalse(playing.goesOn());
	}

	@Test
	void anAiThatListensMayThinkForAsLongAsItLikes() {
		playing.listens(true);
		assertTrue(playing.goesOn(), "before its first call");
		control.admit("get_status");
		thinks(10 * Playing.LONGEST_THOUGHT);
		assertTrue(playing.goesOn(), "long after its last one");
		playing.listens(false);
		assertFalse(playing.goesOn(), "once it has gone");
	}

	/** A new session can begin to listen before the server sees that the old one is over. */
	@Test
	void oneThatListensIsEnough() {
		playing.listens(true);
		playing.listens(true);
		playing.listens(false);
		assertTrue(playing.goesOn());
	}

	@Test
	void theTimeBeginsWhenTheActionEnds() {
		control.admit("goto");
		for (int i = 0; i < 2 * Playing.LONGEST_THOUGHT; i++) playing.tick(true);
		thinks(Playing.LONGEST_THOUGHT - 1);
		assertTrue(playing.goesOn());
		playing.tick(false);
		assertFalse(playing.goesOn());
	}

	@Test
	void aCallThatIsRefusedDoesNotCount() {
		control.togglePause();
		control.admit("goto");
		playing.tick(false);
		assertFalse(playing.goesOn());
	}

	private void thinks(int ticks) {
		for (int i = 0; i < ticks; i++) playing.tick(false);
	}
}
