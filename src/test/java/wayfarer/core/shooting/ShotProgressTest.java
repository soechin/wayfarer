package wayfarer.core.shooting;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.shooting.ShotProgress.Sign;
import wayfarer.core.shooting.ShotProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShotProgressTest {
	private static final int DRAW = 22;
	private final ShotProgress progress = new ShotProgress(DRAW);

	@Test
	void waitsForEachArrowAndThenShootsAnother() {
		assertEquals(State.SHOOTING, progress.tick(Sign.NONE));
		progress.shot();
		for (int i = 0; i < ShotProgress.FLIGHT; i++) assertEquals(State.FLYING, progress.tick(Sign.NONE));
		assertEquals(State.SHOOTING, progress.tick(Sign.NONE));
		assertEquals(1, progress.shots());
	}

	@Test
	void isOverWhenOneHasHit() {
		progress.shot();
		assertEquals(State.FLYING, progress.tick(Sign.NONE));
		assertEquals(State.HIT, progress.tick(Sign.CHANGE));
	}

	@Test
	void waitsForWhatTheArrowThatSticksChanges() {
		progress.shot();
		assertEquals(State.FLYING, progress.tick(Sign.ARROW));
		assertEquals(State.FLYING, progress.tick(Sign.ARROW));
		assertEquals(State.HIT, progress.tick(Sign.CHANGE));
	}

	@Test
	void anArrowThatChangesNothingHasHitToo() {
		progress.shot();
		for (int i = 0; i < WaitLimits.REACTION; i++) assertEquals(State.FLYING, progress.tick(Sign.ARROW), "tick " + i);
		assertEquals(State.HIT, progress.tick(Sign.ARROW));
	}

	@Test
	void anArrowThatIsGoneAgainHasHitToo() {
		progress.shot();
		assertEquals(State.FLYING, progress.tick(Sign.ARROW));
		for (int i = 1; i < WaitLimits.REACTION; i++) assertEquals(State.FLYING, progress.tick(Sign.NONE), "tick " + i);
		assertEquals(State.HIT, progress.tick(Sign.NONE));
	}

	@Test
	void anArrowThatHitsLateCountsWhileTheNextShotIsDue() {
		progress.shot();
		for (int i = 0; i < ShotProgress.FLIGHT; i++) progress.tick(Sign.NONE);
		assertEquals(State.SHOOTING, progress.tick(Sign.NONE));
		assertEquals(State.FLYING, progress.tick(Sign.ARROW));
	}

	@Test
	void whatChangesBeforeTheFirstShotIsNoHit() {
		assertEquals(State.SHOOTING, progress.tick(Sign.CHANGE));
		assertEquals(State.SHOOTING, progress.tick(Sign.ARROW));
	}

	@Test
	void givesUpAfterSeveralArrows() {
		int ticks = 0;
		while (progress.shots() < Misses.MOST) {
			State state = progress.tick(Sign.NONE);
			ticks++;
			if (state == State.SHOOTING) progress.shot();
		}
		for (int i = 0; i < ShotProgress.FLIGHT; i++) assertEquals(State.FLYING, progress.tick(Sign.NONE));
		assertEquals(State.MISSED, progress.tick(Sign.NONE));
		assertTrue(ticks + ShotProgress.FLIGHT < ShotProgress.maxTicks(DRAW));
	}

	@Test
	void givesUpWhenSomethingStaysInTheWay() {
		progress.shot();
		for (int i = 0; i < ShotProgress.FLIGHT; i++) progress.tick(Sign.NONE);
		for (int i = 0; i < DRAW + WaitLimits.BLOCKED; i++) assertEquals(State.SHOOTING, progress.tick(Sign.NONE), "tick " + i);
		assertEquals(State.BLOCKED, progress.tick(Sign.NONE));
	}

	@Test
	void waitsLongEnoughForTheFarthestArrow() {
		int flight = ShotProgress.FLIGHT - WaitLimits.REACTION;
		for (int up = 0; up < 90; up++) {
			double angle = Math.toRadians(up);
			assertTrue(Aim.at(0, Aim.FARTHEST * Math.sin(angle), Aim.FARTHEST * Math.cos(angle)).ticks() <= flight, up + " degrees up");
		}
	}
}
