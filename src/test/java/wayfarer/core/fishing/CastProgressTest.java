package wayfarer.core.fishing;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.fishing.CastProgress.Line;
import wayfarer.core.fishing.CastProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CastProgressTest {
	private final CastProgress progress = new CastProgress();

	@Test
	void castsWaitsForABiteAndReelsIn() {
		assertEquals(State.CASTING, tick(Line.NONE));
		assertEquals(State.WAITING, pressed(Line.NONE));
		assertEquals(State.WAITING, tick(Line.FLYING));
		assertEquals(State.WAITING, tick(Line.FLOATING));
		assertEquals(State.REELING, tick(Line.BITING));
		assertEquals(State.WAITING, pressed(Line.BITING));
		assertEquals(State.IN, tick(Line.NONE));
		assertFalse(progress.strayed());
	}

	@Test
	void aBiteMayTakeLong() {
		tick(Line.FLOATING);
		for (int i = 0; i < 60 * WaitLimits.SECOND; i++) assertEquals(State.WAITING, tick(Line.FLOATING));
	}

	@Test
	void theKeyIsPressedAgainOnlyUntilItWorks() {
		assertEquals(State.CASTING, tick(Line.NONE));
		assertEquals(State.CASTING, tick(Line.NONE));
		assertEquals(State.WAITING, pressed(Line.NONE));
		assertEquals(State.WAITING, tick(Line.NONE));
		assertEquals(State.REELING, tick(Line.BITING));
		assertEquals(State.REELING, tick(Line.BITING));
		assertEquals(State.WAITING, pressed(Line.BITING));
		assertEquals(State.WAITING, tick(Line.BITING));
	}

	@Test
	void reelsInAlsoWhenTheBiteIsOver() {
		tick(Line.FLOATING);
		tick(Line.BITING);
		assertEquals(State.REELING, tick(Line.FLOATING));
	}

	@Test
	void aLineThatIsOutAlreadyIsNotCastAgain() {
		assertEquals(State.WAITING, tick(Line.FLOATING));
		assertEquals(State.REELING, tick(Line.BITING));
	}

	@Test
	void aLineCanComeInByItselfWhileItIsReeledIn() {
		tick(Line.BITING);
		assertEquals(State.IN, tick(Line.NONE));
	}

	@Test
	void whatTheBobberCatchesOnTheWayIsReeledIn() {
		tick(Line.FLYING);
		assertEquals(State.REELING, tick(Line.HOOKED));
		assertTrue(progress.strayed());
		pressed(Line.HOOKED);
		assertEquals(State.IN, tick(Line.NONE));
		assertTrue(progress.strayed());
	}

	@Test
	void aBobberThatStaysOnABlockIsReeledIn() {
		for (int i = 0; i < 10; i++) assertEquals(State.WAITING, tick(Line.ASHORE));
		assertEquals(State.REELING, tick(Line.ASHORE));
		assertTrue(progress.strayed());
	}

	@Test
	void alsoWhenItIsNotAlwaysSeenToLieThere() {
		for (int i = 0; i < 10; i++) {
			assertEquals(State.WAITING, tick(Line.ASHORE));
			assertEquals(State.WAITING, tick(Line.FLYING));
		}
		assertEquals(State.REELING, tick(Line.ASHORE));
		assertTrue(progress.strayed());
	}

	@Test
	void oneThatOnlyTouchesItIsNot() {
		for (int i = 0; i < 10; i++) tick(Line.ASHORE);
		tick(Line.FLOATING);
		assertEquals(State.WAITING, tick(Line.ASHORE));
	}

	@Test
	void aBobberThatDoesNotComeDownIsReeledIn() {
		for (int i = 0; i < 5 * WaitLimits.SECOND; i++) assertEquals(State.WAITING, tick(Line.FLYING));
		assertEquals(State.REELING, tick(Line.FLYING));
		assertTrue(progress.strayed());
	}

	@Test
	void oneThatWasInTheWaterMayBob() {
		tick(Line.FLOATING);
		for (int i = 0; i < 6 * WaitLimits.SECOND; i++) assertEquals(State.WAITING, tick(Line.FLYING));
	}

	@Test
	void reelsInWhenItIsTime() {
		tick(Line.FLOATING);
		assertEquals(State.REELING, progress.tick(Line.FLOATING, false, true));
		assertFalse(progress.strayed());
	}

	@Test
	void aLineThatIsGoneEndsIt() {
		tick(Line.FLOATING);
		assertEquals(State.GONE, tick(Line.NONE));
	}

	@Test
	void aPlayerWhoCannotPressTheKeyEndsIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.CASTING, tick(Line.NONE));
		assertEquals(State.BLOCKED, tick(Line.NONE));
	}

	@Test
	void alsoWhenTheLineIsOut() {
		// Neither what was waited for before the cast nor before the bobber came counts.
		for (int i = 0; i < WaitLimits.BLOCKED; i++) tick(Line.NONE);
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, pressed(Line.NONE));
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.REELING, tick(Line.BITING));
		assertEquals(State.BLOCKED, tick(Line.BITING));
	}

	@Test
	void aServerThatDoesNotCastEndsIt() {
		tick(Line.NONE);
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, pressed(Line.NONE));
		assertEquals(State.UNCONFIRMED, tick(Line.NONE));
	}

	@Test
	void oneThatDoesNotReelInDoesToo() {
		tick(Line.BITING);
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, pressed(Line.BITING));
		assertEquals(State.UNCONFIRMED, tick(Line.BITING));
	}

	@Test
	void theLongestCastIsOutWithinItsTicks() {
		int ticks = 1;
		for (int i = 0; i < WaitLimits.BLOCKED; i++, ticks++) assertEquals(State.CASTING, tick(Line.NONE));
		while (pressed(Line.NONE) == State.WAITING) ticks++;
		assertEquals(CastProgress.CAST_TICKS, ticks);
	}

	@Test
	void theLongestPullEndsWithinItsTicks() {
		tick(Line.FLOATING);
		int ticks = 1;
		for (int i = 0; i < WaitLimits.BLOCKED; i++, ticks++) assertEquals(State.REELING, progress.tick(Line.FLOATING, false, true));
		while (progress.tick(Line.FLOATING, true, true) == State.WAITING) ticks++;
		assertEquals(CastProgress.REEL_TICKS, ticks);
	}

	private State tick(Line line) {
		return progress.tick(line, false, false);
	}

	private State pressed(Line line) {
		return progress.tick(line, true, false);
	}
}
