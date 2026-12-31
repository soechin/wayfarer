package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.using.OrderProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderProgressTest {
	/** As long as a pet can wait after its owner was hurt, and then the answer of the server. */
	private static final int UNTIL_IT_SITS = 100 + WaitLimits.REACTION;

	@Test
	void isDoneWhenThePetDoesIt() {
		OrderProgress progress = new OrderProgress(PetOrder.SIT);
		assertEquals(State.CLICKING, progress.tick(false, false));
		assertEquals(State.WAITING, progress.tick(true, false));
		assertEquals(State.DONE, progress.tick(true, true));
	}

	@Test
	void clicksOnceMoreWhenThePetHadThatOrderAlready() {
		OrderProgress progress = new OrderProgress(PetOrder.STAND);
		waits(progress, WaitLimits.REACTION);
		assertEquals(State.CLICKING, progress.tick(true, false));
		assertEquals(State.WAITING, progress.tick(true, false));
		assertEquals(State.DONE, progress.tick(true, true));
	}

	@Test
	void givesUpAfterTheSecondClick() {
		OrderProgress progress = new OrderProgress(PetOrder.STAND);
		waits(progress, WaitLimits.REACTION);
		assertEquals(State.CLICKING, progress.tick(true, false));
		waits(progress, WaitLimits.REACTION);
		assertEquals(State.GIVEN_UP, progress.tick(true, false));
	}

	@Test
	void waitsLongerForOneThatIsToSitDown() {
		OrderProgress progress = new OrderProgress(PetOrder.SIT);
		waits(progress, UNTIL_IT_SITS);
		assertEquals(State.CLICKING, progress.tick(true, false));
	}

	@Test
	void givesUpWhenNoClickIsPossible() {
		OrderProgress progress = new OrderProgress(PetOrder.SIT);
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.CLICKING, progress.tick(false, false));
		assertEquals(State.BLOCKED, progress.tick(false, false));
	}

	@Test
	void endsWithinItsTime() {
		for (PetOrder order : PetOrder.values()) {
			OrderProgress progress = new OrderProgress(order);
			int ticks = 0;
			State state = null;
			while (state != State.GIVEN_UP) {
				// A click comes as late as possible, but still comes.
				state = progress.tick(ticks >= WaitLimits.BLOCKED, false);
				ticks++;
			}
			assertTrue(ticks <= OrderProgress.maxTicks(order), order + " took " + ticks);
		}
	}

	private static void waits(OrderProgress progress, int ticks) {
		for (int i = 0; i < ticks; i++) assertEquals(State.WAITING, progress.tick(true, false), "tick " + i);
	}
}
