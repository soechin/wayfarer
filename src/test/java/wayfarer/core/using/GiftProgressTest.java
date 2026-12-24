package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.using.GiftProgress.Open;
import wayfarer.core.using.GiftProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GiftProgressTest {
	private final GiftProgress gift = new GiftProgress();

	@Test
	void isAnsweredOnceThePiglinHasPutTheGoldAway() {
		assertEquals(State.CLICKING, gift.tick(false, false, false));
		assertEquals(State.WAITING, gift.tick(true, false, false));
		assertEquals(State.TAKEN, gift.tick(true, true, false));
		for (int i = 0; i < 2 * GiftProgress.SHOWN; i++) assertEquals(State.WAITING, gift.tick(true, true, true));
		assertEquals(State.ANSWERED, gift.tick(true, true, false));
	}

	@Test
	void theServerCanAnswerTheClickBeforeTheNextTick() {
		assertEquals(State.TAKEN, gift.tick(true, true, true));
	}

	@Test
	void thePiglinCanBeSeenWithTheGoldALittleLater() {
		gift.tick(true, true, false);
		for (int i = 0; i < GiftProgress.SHOWN; i++) assertEquals(State.WAITING, gift.tick(true, true, false));
		assertEquals(State.ANSWERED, gift.tick(true, true, false));
	}

	@Test
	void doesNotClickAgainWhenThePiglinTakesNothing() {
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, gift.tick(true, false, false));
		assertEquals(State.REFUSED, gift.tick(true, false, false));
	}

	@Test
	void norWhenTheKeyIsNoLongerSeenAsPressed() {
		gift.tick(true, false, false);
		assertEquals(State.WAITING, gift.tick(false, false, false));
	}

	@Test
	void somethingThatStaysInTheWayEndsIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.CLICKING, gift.tick(false, false, false));
		assertEquals(State.BLOCKED, gift.tick(false, false, false));
	}

	@Test
	void doesNotWaitForeverForAPiglinThatKeepsLooking() {
		gift.tick(true, true, true);
		for (int i = 0; i < GiftProgress.LONGEST_LOOK; i++) assertEquals(State.WAITING, gift.tick(true, true, true));
		assertEquals(State.UNANSWERED, gift.tick(true, true, true));
	}

	@Test
	void saysWhatIsNotKnownYet() {
		gift.tick(false, false, false);
		assertEquals(Open.NOTHING, gift.open());
		gift.tick(true, false, false);
		assertEquals(Open.TAKING, gift.open());
		gift.tick(true, true, false);
		assertEquals(Open.ANSWER, gift.open());
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 0;
		for (int i = 0; i < WaitLimits.BLOCKED; i++, ticks++) gift.tick(false, false, false);
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++, ticks++) gift.tick(true, false, false);
		State state = State.WAITING;
		for (; state != State.UNANSWERED; ticks++) state = gift.tick(true, true, true);
		assertEquals(GiftProgress.MAX_TICKS, ticks);
	}
}
