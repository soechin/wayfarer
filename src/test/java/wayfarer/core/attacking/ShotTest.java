package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Stride.At;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Arrows that come from 8 blocks to the south, where they need 5 ticks to the player,. */
class ShotTest {
	private static final List<At> STANDING = Collections.nCopies(12, new At(0, 0));
	/** To the east, 0.28 blocks in a tick. */
	private static final List<At> SPRINTING = IntStream.rangeClosed(1, 12).mapToObj(t -> new At(0.28 * t, 0)).toList();

	@Test
	void oneInTheAirHitsWhoeverStandsInItsWay() {
		assertEquals(1, flying(0).chance(STANDING));
		assertEquals(1, flying(0.4).chance(STANDING), 1e-9, "within the width of the body");
		assertEquals(0.5, flying(0.88).chance(STANDING), 1e-9, "it may");
		assertEquals(0, flying(1.2).chance(STANDING), 1e-9, "past them");
	}

	@Test
	void oneInTheAirMissesWhoeverGetsOutOfItsWay() {
		assertEquals(0, flying(0).chance(SPRINTING), 1e-9);
		assertEquals(1, flying(1).chance(SPRINTING), 1e-9, "they walk into its way");
	}

	@Test
	void oneThatIsPastThePlayerDoesNotMatter() {
		assertEquals(0, Shot.flying(0, -2, 0, -1.6, 9, 4).chance(STANDING));
	}

	@Test
	void oneThatWillBeShotHitsWhoeverStandsOrWalksInItsLine() {
		assertEquals(1, Shot.coming(0, 8, 3, 0, 0.103, 4).chance(STANDING));
		List<At> closer = IntStream.rangeClosed(1, 12).mapToObj(t -> new At(0, 0.2 * t)).toList();
		assertEquals(1, Shot.coming(0, 8, 3, 0, 0.103, 4).chance(closer));
	}

	@Test
	void oneThatWillBeShotMissesWhoeverRunsAcross() {
		assertEquals(0, Shot.coming(0, 8, 3, 0, 0.103, 4).chance(SPRINTING), 0.025);
		assertEquals(1, Shot.coming(0, 1, 3, 0, 0.103, 4).chance(SPRINTING.subList(0, 5)), 0.125, "there is no time for it");
	}

	/** As one with a loaded crossbow, that waits for 0 to 20 ticks. */
	@Test
	void oneThatMayBeShotAnyMomentIsAsLikelyInEach() {
		List<At> stops = IntStream.rangeClosed(1, 12).mapToObj(t -> new At(0.28 * Math.min(4, t), 0)).toList();
		double soon = Shot.coming(0, 8, 0, 0, 0.103, 4).chance(stops);
		assertEquals(1, Shot.coming(0, 8, 4, 0, 0.103, 4).chance(stops));
		assertTrue(Shot.coming(0, 8, 0, 20, 0.103, 4).chance(stops) > soon && Shot.coming(0, 8, 0, 20, 0.103, 4).chance(stops) < 1);
	}

	/** Vanilla: it hits what is up to 0.3 blocks beside it, but less in its first ticks. */
	@Test
	void oneThatWasJustShotIsNarrower() {
		assertTrue(Shot.flying(0.7, 1, 0, -1.6, 0, 4).chance(STANDING) < Shot.flying(0.7, 1, 0, -1.6, 9, 4).chance(STANDING));
	}

	@Test
	void tellsWhenItIsAtThePlayer() {
		assertEquals(5, flying(0).until(new At(0, 0)));
		assertEquals(3 + 5, Shot.coming(0, 8, 3, 0, 0.103, 4).until(new At(0, 0)));
		assertEquals(5, Shot.flying(8, 0, -1.6, 0, 9, 4).until(new At(0, 0)));
	}

	private static Shot flying(double x) {
		return Shot.flying(x, 8, 0, -1.6, 9, 4);
	}
}
