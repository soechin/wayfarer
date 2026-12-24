package wayfarer.core.writing;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.LateScreen;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.writing.SignProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignProgressTest {
	private final SignProgress progress = new SignProgress();

	@Test
	void theTextIsWrittenOnceTheScreenIsOpen() {
		assertEquals(State.OPENING, progress.tick(false, false, false, false));
		assertEquals(State.WAITING, progress.tick(true, false, false, false));
		assertFalse(progress.written());
		assertEquals(State.WRITING, progress.tick(true, true, true, false));
		assertTrue(progress.written());
		assertEquals(State.WAITING, progress.tick(true, true, false, false));
		assertEquals(State.DONE, progress.tick(true, true, false, true));
	}

	@Test
	void anotherTextBeforeItIsWrittenIsNotTheOwnOne() {
		assertEquals(State.OPENING, progress.tick(false, false, false, true));
		assertEquals(State.WAITING, progress.tick(true, false, false, true));
	}

	@Test
	void somethingStaysInTheWay() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.OPENING, progress.tick(false, false, false, false));
		assertEquals(State.BLOCKED, progress.tick(false, false, false, false));
	}

	@Test
	void theServerAnswersWithoutOpeningTheScreen() {
		for (int i = 0; i < LateScreen.LATER; i++) assertEquals(State.WAITING, progress.tick(true, true, false, false));
		assertEquals(State.NOT_OPENED, progress.tick(true, true, false, false));
	}

	@Test
	void theServerDoesNotAnswerTheClick() {
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, progress.tick(true, false, false, false));
		assertEquals(State.NOT_OPENED, progress.tick(true, false, false, false));
	}

	@Test
	void theServerDoesNotConfirmTheTextAndThatIsTheLongest() {
		int ticks = 0;
		for (int i = 0; i < WaitLimits.BLOCKED; i++, ticks++) assertEquals(State.OPENING, progress.tick(false, false, false, false));
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++, ticks++) assertEquals(State.WAITING, progress.tick(true, false, false, false));
		assertEquals(State.WRITING, progress.tick(true, false, true, false));
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++, ticks++) assertEquals(State.WAITING, progress.tick(true, false, false, false));
		assertEquals(State.UNCONFIRMED, progress.tick(true, false, false, false));
		assertEquals(SignProgress.MAX_TICKS, ticks + 2);
	}
}
