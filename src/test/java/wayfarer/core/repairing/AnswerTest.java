package wayfarer.core.repairing;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.repairing.Answer.State;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnswerTest {
	private final Answer answer = new Answer();

	@Test
	void theNumbersGetATickMoreThanTheItems() {
		assertEquals(State.WAITING, answer.tick(false));
		assertEquals(State.WAITING, answer.tick(true));
		assertEquals(State.TOLD, answer.tick(true));
	}

	@Test
	void aServerThatDoesNotAnswerIsNotWaitedForAnyLonger() {
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, answer.tick(false));
		assertEquals(State.SILENT, answer.tick(false));
	}

	@Test
	void anAnswerInTheLastTickStillCounts() {
		int ticks = 1;
		for (; ticks <= WaitLimits.UNCONFIRMED; ticks++) assertEquals(State.WAITING, answer.tick(false));
		assertEquals(State.WAITING, answer.tick(true));
		assertEquals(State.TOLD, answer.tick(true));
		assertEquals(Answer.MAX_TICKS, ticks + 1);
	}
}
