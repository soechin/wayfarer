package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.hud.Phrase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LastMoveTest {
	private static final Phrase SHIELD = new Phrase("raising the shield");
	private static final Phrase ASIDE = new Phrase("stepping aside");

	private final LastMove move = new LastMove();

	private void wait(int ticks) {
		for (int i = 0; i < ticks; i++) move.tick();
	}

	@Test
	void itIsShownForASecondAfterIt() {
		assertNull(move.text(), "at first");
		move.now(SHIELD);
		wait(WaitLimits.SECOND - 1);
		assertEquals(SHIELD, move.text());
		wait(1);
		assertNull(move.text());
		wait(1);
		assertNull(move.text(), "later");
	}

	@Test
	void theNextOneTakesItsPlaceAtOnceAndForItsWholeTime() {
		move.now(SHIELD);
		wait(1);
		move.now(ASIDE);
		assertEquals(ASIDE, move.text());
		wait(LastMove.SHOWN - 1);
		assertEquals(ASIDE, move.text());
		wait(1);
		assertNull(move.text());
	}

	@Test
	void forgetsAtOnce() {
		move.now(SHIELD);
		move.forget();
		assertNull(move.text());
	}
}
