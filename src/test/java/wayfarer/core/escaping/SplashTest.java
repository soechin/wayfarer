package wayfarer.core.escaping;

import org.junit.jupiter.api.Test;
import wayfarer.core.escaping.Splash.Move;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SplashTest {
	private final Splash splash = new Splash();

	@Test
	void doesNothingWhenTheFallDoesNotHurt() {
		assertEquals(Move.NOTHING, splash.next(false, false, false, false));
	}

	@Test
	void getsReadyUntilTheGroundIsWithinReach() {
		assertEquals(Move.GET_READY, splash.next(true, false, false, false));
		assertEquals(Move.POUR, splash.next(true, true, false, false));
	}

	@Test
	void takesTheWaterBackOnceTheyAreInIt() {
		assertEquals(Move.FALL, splash.next(false, false, true, false));
		assertEquals(Move.TAKE_BACK, splash.next(false, false, true, true));
		assertEquals(Move.NOTHING, splash.next(false, false, false, true));
	}

	@Test
	void givesUpWaterThatStaysThere() {
		pourAndGiveUp();
		assertEquals(Move.NOTHING, splash.next(false, false, true, true));
	}

	@Test
	void triesAsOftenWithTheNextWater() {
		pourAndGiveUp();
		pourAndGiveUp();
	}

	@Test
	void countsTheTriesAlsoWhenTheWaterIsGoneInBetween() {
		splash.next(true, true, false, false);
		for (int i = 0; i < Splash.TRIES; i++) {
			assertEquals(Move.TAKE_BACK, splash.next(false, false, true, true));
			splash.next(false, false, false, true);
		}
		assertEquals(Move.NOTHING, splash.next(false, false, true, true));
	}

	private void pourAndGiveUp() {
		assertEquals(Move.POUR, splash.next(true, true, false, false));
		for (int i = 0; i < Splash.TRIES; i++) assertEquals(Move.TAKE_BACK, splash.next(false, false, true, true));
		assertEquals(Move.NOTHING, splash.next(false, false, true, true));
	}
}
