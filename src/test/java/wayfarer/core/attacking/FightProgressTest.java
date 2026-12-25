package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightProgress.Click;
import wayfarer.core.attacking.FightProgress.State;
import wayfarer.core.control.WaitLimits;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FightProgressTest {
	private final FightProgress progress = new FightProgress(true);

	@Test
	void theNextHitWaitsForTheAnswerToTheLast() {
		assertTrue(progress.mayHit());
		assertEquals(State.FIGHTING, inReach(Click.SENT, false));
		assertFalse(progress.mayHit());
		assertEquals(State.FIGHTING, inReach(Click.NONE, true));
		assertTrue(progress.mayHit());
	}

	@Test
	void theAnswerCanComeBeforeTheNextTick() {
		inReach(Click.SENT, true);
		assertTrue(progress.mayHit());
	}

	@Test
	void withoutAnAnswerItIsTriedAgain() {
		assertEquals(State.FIGHTING, nothingComesOfIt());
		assertTrue(progress.mayHit());
	}

	@Test
	void severalHitsWithoutAnEffectEndIt() {
		for (int i = 1; i < FightProgress.MOST_WITHOUT_EFFECT; i++) assertEquals(State.FIGHTING, nothingComesOfIt());
		assertEquals(State.NO_EFFECT, nothingComesOfIt());
	}

	@Test
	void onlyHitsInARowCount() {
		for (int i = 1; i < FightProgress.MOST_WITHOUT_EFFECT; i++) nothingComesOfIt();
		inReach(Click.SENT, true);
		assertEquals(State.FIGHTING, nothingComesOfIt());
	}

	@Test
	void somethingThatStaysInTheWayEndsIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.FIGHTING, inReach(Click.MISSED, false));
		assertEquals(State.BLOCKED, inReach(Click.MISSED, false));
	}

	@Test
	void aClickInBetweenStartsThatWaitAnew() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) inReach(Click.MISSED, false);
		inReach(Click.SENT, true);
		assertEquals(State.FIGHTING, inReach(Click.MISSED, false));
	}

	@Test
	void whenNoneComesItIsGivenUp() {
		for (int i = 0; i < FightProgress.COMING; i++) assertEquals(State.FIGHTING, outOfReach(false));
		assertEquals(State.NONE_CAME, outOfReach(false));
	}

	@Test
	void oneInReachStartsThatWaitAnew() {
		for (int i = 0; i < FightProgress.COMING; i++) outOfReach(false);
		inReach(Click.NONE, false);
		assertEquals(State.FIGHTING, outOfReach(false));
	}

	@Test
	void beingShotAtEndsTheWait() {
		assertEquals(State.HURT_FROM_AFAR, outOfReach(true));
	}

	@Test
	void beingShotAtWhileOneComesDoesNot() {
		assertEquals(State.FIGHTING, progress.tick(Click.NONE, false, false, true, true));
	}

	@Test
	void beingShotAtWhileOneIsInReachDoesNot() {
		assertEquals(State.FIGHTING, progress.tick(Click.NONE, false, true, false, true));
	}

	@Test
	void itEndsWithinTheMostTicks() {
		for (int i = 1; i < FightProgress.MAX_TICKS; i++) assertEquals(State.FIGHTING, inReach(Click.NONE, false));
		assertEquals(State.TOO_LONG, inReach(Click.NONE, false));
	}

	@Test
	void selfDefenseDoesNot() {
		FightProgress defense = new FightProgress(false);
		for (int i = 0; i < 2 * FightProgress.MAX_TICKS; i++) assertEquals(State.FIGHTING, defense.tick(Click.NONE, false, true, false, false));
	}

	/** Hits, and waits as long as it takes until the wait for the answer is over. */
	private State nothingComesOfIt() {
		State state = inReach(Click.SENT, false);
		for (int i = 0; i < FightProgress.REACTION; i++) state = inReach(Click.NONE, false);
		return state;
	}

	private State inReach(Click click, boolean reacted) {
		return progress.tick(click, reacted, true, false, false);
	}

	private State outOfReach(boolean shot) {
		return progress.tick(Click.NONE, false, false, false, shot);
	}
}
