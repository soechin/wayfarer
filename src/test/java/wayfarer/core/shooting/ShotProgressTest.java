package wayfarer.core.shooting;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.shooting.ShotProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShotProgressTest {
	private static final int DRAW = 22;
	private final ShotProgress progress = new ShotProgress(DRAW);

	@Test
	void waitsForEachArrowAndThenShootsAnother() {
		assertEquals(State.SHOOTING, progress.tick(false));
		progress.shot();
		for (int i = 0; i < ShotProgress.FLIGHT; i++) assertEquals(State.FLYING, progress.tick(false));
		assertEquals(State.SHOOTING, progress.tick(false));
		assertEquals(1, progress.shots());
	}

	@Test
	void isOverWhenOneHasHit() {
		progress.shot();
		assertEquals(State.FLYING, progress.tick(false));
		assertEquals(State.HIT, progress.tick(true));
	}

	@Test
	void whatChangesBeforeTheFirstShotIsNoHit() {
		assertEquals(State.SHOOTING, progress.tick(true));
	}

	@Test
	void givesUpAfterSeveralArrows() {
		int ticks = 0;
		while (progress.shots() < Misses.MOST) {
			State state = progress.tick(false);
			ticks++;
			if (state == State.SHOOTING) progress.shot();
		}
		for (int i = 0; i < ShotProgress.FLIGHT; i++) assertEquals(State.FLYING, progress.tick(false));
		assertEquals(State.MISSED, progress.tick(false));
		assertTrue(ticks + ShotProgress.FLIGHT < ShotProgress.maxTicks(DRAW));
	}

	@Test
	void givesUpWhenSomethingStaysInTheWay() {
		progress.shot();
		for (int i = 0; i < ShotProgress.FLIGHT; i++) progress.tick(false);
		for (int i = 0; i < DRAW + WaitLimits.BLOCKED; i++) assertEquals(State.SHOOTING, progress.tick(false), "tick " + i);
		assertEquals(State.BLOCKED, progress.tick(false));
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
