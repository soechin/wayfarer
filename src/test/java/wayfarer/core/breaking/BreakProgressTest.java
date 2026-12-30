package wayfarer.core.breaking;

import org.junit.jupiter.api.Test;
import wayfarer.core.breaking.BreakProgress.State;
import wayfarer.core.control.WaitLimits;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BreakProgressTest {
	private static final int ESTIMATE = 10;
	/** The number of the last change sent before the block is gone. */
	private static final int SENT = 7;

	private final BreakProgress progress = new BreakProgress(ESTIMATE);

	@Test
	void aBlockTakesAsManyTicksAsItsPartsRoundedUp() {
		assertEquals(4, BreakProgress.ticks(0.3f));
		assertEquals(1, BreakProgress.ticks(2));
	}

	@Test
	void blocksThatTakeLongerThanTheLimitAreTooSlow() {
		assertFalse(BreakProgress.tooSlow(BreakProgress.MAX_HITTING));
		assertTrue(BreakProgress.tooSlow(BreakProgress.MAX_HITTING + 1));
	}

	@Test
	void aBlockIsBrokenOnceTheServerConfirmsIt() {
		assertEquals(State.HITTING, progress.tick(true, false, false, SENT - 1, SENT - 1));
		assertTrue(progress.hitting());
		assertEquals(State.CONFIRMING, progress.tick(true, true, true, SENT, SENT - 1));
		assertFalse(progress.hitting());
		assertEquals(State.BROKEN, progress.tick(false, false, true, SENT, SENT));
	}

	@Test
	void laterChangesDoNotDelayTheConfirmation() {
		progress.tick(true, true, true, SENT, SENT - 1);
		assertEquals(State.BROKEN, progress.tick(false, false, true, SENT + 1, SENT));
	}

	@Test
	void hitsThatKeepMissingEndIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.HITTING, progress.tick(false, false, false, 0, 0));
		assertEquals(State.BLOCKED, progress.tick(false, false, false, 0, 0));
	}

	@Test
	void oneHitStartsTheWaitForMissesAgain() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) progress.tick(false, false, false, 0, 0);
		progress.tick(true, false, false, 0, 0);
		assertEquals(State.HITTING, progress.tick(false, false, false, 0, 0));
	}

	@Test
	void remembersThatThePlayerHadToLeaveOff() {
		assertFalse(progress.hasLeftOff());
		progress.leaveOff();
		assertTrue(progress.hasLeftOff());
	}

	@Test
	void toLeaveOffAfterTheLastHitChangesNothing() {
		progress.tick(true, true, true, SENT, SENT - 1);
		progress.leaveOff();
		assertFalse(progress.hasLeftOff());
	}

	@Test
	void hittingForTooLongEndsIt() {
		for (int i = 0; i < BreakProgress.MAX_HITTING; i++) assertEquals(State.HITTING, progress.tick(true, false, false, 0, 0));
		assertEquals(State.TOO_LONG, progress.tick(true, false, false, 0, 0));
	}

	@Test
	void aServerThatDoesNotAnswerEndsIt() {
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.CONFIRMING, progress.tick(false, false, true, SENT, SENT - 1));
		assertEquals(State.UNCONFIRMED, progress.tick(false, false, true, SENT, SENT - 1));
	}

	@Test
	void aBlockTheServerBreaksLaterIsBroken() {
		progress.tick(true, true, true, SENT, SENT - 1);
		for (int i = 0; i < ESTIMATE; i++) assertEquals(State.CONFIRMING, progress.tick(false, false, false, SENT, SENT));
		assertEquals(State.BROKEN, progress.tick(false, false, true, SENT, SENT));
	}

	@Test
	void aBlockTheServerPutsBackForGoodIsNotBroken() {
		progress.tick(true, true, true, SENT, SENT - 1);
		for (int i = 0; i < ESTIMATE + BreakProgress.PUT_BACK_MARGIN; i++) {
			assertEquals(State.CONFIRMING, progress.tick(false, false, false, SENT, SENT));
		}
		assertEquals(State.PUT_BACK, progress.tick(false, false, false, SENT, SENT));
	}

	@Test
	void aServerMayPutTheBlockBackBeforeTheNextTick() {
		assertEquals(State.CONFIRMING, progress.tick(true, true, false, SENT, SENT));
		assertFalse(progress.hitting());
	}

	/** When the player pauses the AI, for example. */
	@Test
	void anEarlyEndTellsOfALastHitWithoutAnAnswer() {
		for (State state : State.values()) {
			String told = switch (state) {
				case CONFIRMING, UNCONFIRMED -> "breaking dirt, after the last hit, which the server had not confirmed yet";
				case HITTING, BROKEN, BLOCKED, TOO_LONG, PUT_BACK -> "breaking dirt";
			};
			assertEquals(told, BreakProgress.soFar("breaking dirt", state));
		}
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 0;
		while (ticks < BreakProgress.MAX_HITTING) {
			progress.tick(true, false, false, SENT - 1, SENT - 1);
			ticks++;
		}
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++, ticks++) progress.tick(true, true, true, SENT, SENT - 1);
		State state;
		do {
			state = progress.tick(false, false, false, SENT, SENT);
			ticks++;
		} while (state == State.CONFIRMING);
		assertEquals(progress.maxTicks(), ticks);
	}
}
