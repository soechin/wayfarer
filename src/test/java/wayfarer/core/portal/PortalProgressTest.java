package wayfarer.core.portal;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.portal.PortalProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortalProgressTest {
	private final PortalProgress progress = new PortalProgress();

	private State inPortal() {
		return progress.tick(false, true, true);
	}

	/** On the other side, while the world is still loading. */
	private State loading() {
		return progress.tick(true, false, false);
	}

	@Test
	void theWorldOnTheOtherSideLoadsBeforeThePlayerGoesOn() {
		assertEquals(State.WAITING, inPortal());
		assertEquals(State.WAITING, loading());
		assertEquals(State.THROUGH, progress.tick(true, true, false));
	}

	@Test
	void leavingThePortalOnThisSideEndsIt() {
		inPortal();
		assertEquals(State.OUTSIDE, progress.tick(false, true, false));
	}

	@Test
	void aPortalThatTakesNobodyAwayEndsIt() {
		for (int i = 0; i < PortalProgress.TAKING; i++) assertEquals(State.WAITING, inPortal());
		assertEquals(State.NOT_TAKEN, inPortal());
	}

	@Test
	void aWorldThatDoesNotLoadEndsIt() {
		for (int i = 0; i < WaitLimits.LOADING; i++) assertEquals(State.WAITING, loading());
		assertEquals(State.NOT_LOADED, loading());
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 0;
		for (int i = 0; i < PortalProgress.TAKING; i++, ticks++) inPortal();
		State state;
		do {
			state = loading();
			ticks++;
		} while (state == State.WAITING);
		assertEquals(PortalProgress.MAX_TICKS, ticks);
	}

	@Test
	void aWayThatTakesTooLongEndsSoThatTheRestFitsIntoTheLongestCall() {
		for (int i = 0; i < PortalProgress.WALKING; i++) assertTrue(progress.walksOn());
		assertFalse(progress.walksOn());
		assertEquals(WaitLimits.LONGEST_CALL, PortalProgress.maxTicks(PortalProgress.WALKING + 1));
		assertEquals(10 + PortalProgress.MAX_TICKS, PortalProgress.maxTicks(10), "a short walk ends by itself");
	}
}
