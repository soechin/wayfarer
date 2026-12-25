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
