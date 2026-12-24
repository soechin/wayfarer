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

	@Test
	void afterAClickThatIsNeverAnsweredItIsClosedForFiveSeconds() {
		LateScreen unanswered = LateScreen.unanswered(CLICK);
		for (int i = 0; i < 100; i++) assertEquals(State.WAITING, unanswered.tick(false, CLICK, 0));
		assertEquals(State.CLOSING, unanswered.tick(true, CLICK, 0));
	}

	@Test
	void fiveSecondsAfterAClickThatIsNeverAnsweredNoneIsExpected() {
		LateScreen unanswered = LateScreen.unanswered(CLICK);
		for (int i = 0; i < 100; i++) assertEquals(State.WAITING, unanswered.tick(false, CLICK, 0));
		assertEquals(State.OVER, unanswered.tick(false, CLICK, 0));
	}

	/** Otherwise a trade that did not open would close the next one. */
	@Test
	void whatOpensAfterTheClickThatFollowsOneThatIsNeverAnsweredStaysOpen() {
		assertEquals(State.OVER, LateScreen.unanswered(CLICK).tick(true, CLICK + 1, 0));
	}
}
