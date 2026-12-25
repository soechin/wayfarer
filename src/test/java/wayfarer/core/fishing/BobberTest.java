package wayfarer.core.fishing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BobberTest {
	private static final double EXACT = 1e-9;
	/** From the eyes of a player on a level shore to the block above the water. */
	private static final double SHORE = 1.62;

	@Test
	void aLevelCastStartsAheadOfTheEyes() {
		Bobber level = Bobber.cast(0, 0);
		assertEquals(0.3, level.along(), EXACT);
		assertEquals(0, level.up(), EXACT);
		assertEquals(1.1, level.speedAlong(), EXACT);
		assertEquals(0, level.speedUp(), EXACT);
	}

	@Test
	void aSteepLookCastsNoSteeperThanVanilla() {
		Bobber down = Bobber.cast(90, 0);
		assertEquals(-5, down.speedUp() / down.speedAlong(), EXACT);
		Bobber up = Bobber.cast(-90, 0);
		assertEquals(5, up.speedUp() / up.speedAlong(), EXACT);
	}

	@Test
	void chanceMakesItFasterOrSlower() {
		assertEquals(1.1 + Bobber.CHANCE, Bobber.cast(0, Bobber.CHANCE).speedAlong(), EXACT);
		assertEquals(1.1 - Bobber.CHANCE, Bobber.cast(0, -Bobber.CHANCE).speedAlong(), EXACT);
	}

	@Test
	void itFallsAndSlowsDownInEveryTick() {
		Bobber next = Bobber.cast(0, 0).next();
		assertEquals(1.4, next.along(), EXACT);
		assertEquals(-0.03, next.up(), EXACT);
		assertEquals(1.1 * 0.92, next.speedAlong(), EXACT);
		assertEquals(-0.03 * 0.92, next.speedUp(), EXACT);
	}

	@Test
	void itFloatsOnForAWhile() {
		// 1.1 blocks a tick * 0.3 * 0.9 / (1 - 0.828)
		assertEquals(0.3 + 1.1 * 0.27 / 0.172, Bobber.cast(0, 0).rest(), EXACT);
	}

	@Test
	void thePitchGetsItToTheWater() {
		for (int distance = 3; distance <= Bobber.REACH; distance++) assertEquals(distance, rest(distance, SHORE), 0.5);
	}

	@Test
	void alsoFromHighAbove() {
		for (int distance = 5; distance <= Bobber.REACH; distance++) assertEquals(distance, rest(distance, Bobber.REACH), 0.5);
	}

	@Test
	void nearerWaterNeedsALookFurtherDown() {
		assertTrue(Bobber.pitch(3, SHORE) > Bobber.pitch(6, SHORE));
		assertTrue(Bobber.pitch(6, SHORE) > Bobber.pitch(12, SHORE));
	}

	private static double rest(double distance, double below) {
		Bobber bobber = Bobber.cast(Bobber.pitch(distance, below), 0);
		while (bobber.up() > -below) bobber = bobber.next();
		return bobber.rest();
	}
}
