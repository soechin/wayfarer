package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.LateScreen.State;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LateScreenTest {
	private static final int CLICK = 7;

	private final LateScreen screen = new LateScreen(CLICK);

	@Test
	void itIsClosedHoweverLateTheServerAnswers() {
		for (int i = 0; i < 10 * WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, screen.tick(false, CLICK, CLICK - 1));
		assertEquals(State.CLOSING, screen.tick(true, CLICK, CLICK - 1));
	}

	@Test
	void itIsClosedWhenItOpensALittleAfterTheAnswer() {
		for (int i = 0; i < LateScreen.LATER; i++) assertEquals(State.WAITING, screen.tick(false, CLICK, CLICK));
		assertEquals(State.CLOSING, screen.tick(true, CLICK, CLICK));
	}

	@Test
	void aSecondAfterTheAnswerNoneIsExpected() {
		for (int i = 0; i < LateScreen.LATER; i++) assertEquals(State.WAITING, screen.tick(false, CLICK, CLICK));
		assertEquals(State.OVER, screen.tick(false, CLICK, CLICK));
	}

	@Test
	void whatOpensAfterTheNextClickStaysOpen() {
		assertEquals(State.WAITING, screen.tick(false, CLICK, CLICK));
		assertEquals(State.OVER, screen.tick(true, CLICK + 1, CLICK));
	}

	@Test
	void aNextClickBeforeTheAnswerChangesNothing() {
		assertEquals(State.WAITING, screen.tick(false, CLICK + 1, CLICK - 1));
		assertEquals(State.CLOSING, screen.tick(true, CLICK + 1, CLICK));
	}
}
