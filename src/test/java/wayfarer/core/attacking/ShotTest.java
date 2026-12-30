package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Stride.At;

import java.util.function.IntFunction;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Arrows that come from 8 blocks to the south, where they need 5 ticks to the player. */
class ShotTest {
	private static final Path STANDING = path(t -> new At(0, 0));
	/** To the east, 0.28 blocks in a tick. */
	private static final Path SPRINTING = path(t -> new At(0.28 * t, 0));

	@Test
	void oneInTheAirHitsWhoeverStandsInItsWay() {
		assertEquals(1, flying(0).chance(STANDING));
		assertEquals(1, flying(0.4).chance(STANDING), 1e-9, "within the width of the body");
		assertEquals(0.5, flying(0.6 + Shot.LATE / 2).chance(STANDING), 1e-9, "it may");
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
	void oneThatWillBeShotMostlyHitsWhoeverStandsOrWalksInItsLine() {
		// It is there after 5 ticks, when it hits what is 0.15 blocks beside it, and strays by up to 0.103 * 8 blocks.
		double standing = Shot.coming(0, 8, 3, 0, 0.103, 4).chance(STANDING);
		assertEquals(1 - Math.pow(1 - 0.45 / (0.103 * 8), 2), standing, 1e-9);
		assertTrue(Shot.coming(0, 8, 3, 0, 0.103, 4).chance(path(t -> new At(0, 0.2 * t))) > standing, "it strays less on a shorter way");
		assertEquals(1, Shot.coming(0, 8, 3, 0, 0.034, 4).chance(STANDING), "it does not stray past them");
	}

	@Test
	void oneThatWillBeShotMissesWhoeverRunsAcross() {
		assertEquals(0, Shot.coming(0, 8, 3, 0, 0.103, 4).chance(SPRINTING), 1e-9);
		assertEquals(1, Shot.coming(0, 1, 3, 0, 0.103, 4).chance(SPRINTING), 1e-9, "there is no time for it");
	}

	/** As one with a loaded crossbow, that waits for 0 to 20 ticks. */
	@Test
	void oneThatMayBeShotAnyMomentIsAsLikelyInEach() {
		Path stops = path(t -> new At(0.28 * Math.min(4, t), 0));
		double soon = Shot.coming(0, 8, 0, 0, 0.103, 4).chance(stops);
		double late = Shot.coming(0, 8, 4, 0, 0.103, 4).chance(stops);
		double any = Shot.coming(0, 8, 0, 20, 0.103, 4).chance(stops);
		assertTrue(soon < any && any < late, soon + " " + any + " " + late);
	}

	/** Vanilla: it strays by the difference of two random numbers, so half of all stray to each side and few of them far. */
	@Test
	void mostStrayByLittle() {
		assertEquals(0.5, Shot.below(0));
		assertEquals(0.5 * 0.5 / 2, Shot.below(-0.5));
		assertEquals(1 - 0.5 * 0.5 / 2, Shot.below(0.5));
		assertEquals(0, Shot.below(-2));
		assertEquals(1, Shot.below(2));
	}

	/** Vanilla: it hits what is up to 0.3 blocks beside it, but less in its first ticks. */
	@Test
	void oneThatWasJustShotIsNarrower() {
		assertTrue(Shot.flying(0.7, 1, 0, -1.6, 0, 4).chance(STANDING) < Shot.flying(0.7, 1, 0, -1.6, 9, 4).chance(STANDING));
	}

	@Test
	void tellsWhenItIsAtThePlayer() {
		assertEquals(4, flying(0).until(new At(0, 0)), "it gets there in the fifth tick from now, on its way from where it is after four");
		assertEquals(3 + 5, Shot.coming(0, 8, 3, 0, 0.103, 4).until(new At(0, 0)));
		assertEquals(4, Shot.flying(8, 0, -1.6, 0, 9, 4).until(new At(0, 0)));
	}

	@Test
	void oneInTheAirIsNearerLater() {
		assertEquals(Shot.flying(0, 8 - 3 * 1.6, 0, -1.6, 12, 4), flying(0).after(new At(0, 0), 3).orElseThrow());
	}

	@Test
	void anArcherShootsLaterAtWhereThePlayerStands() {
		At here = new At(0, 0);
		Shot coming = Shot.coming(0, 8, 3, 20, 0.103, 4);
		assertEquals(coming, coming.after(here, 0).orElseThrow());
		assertEquals(Shot.coming(0, 8, 0, 20, 0.103, 4), coming.after(here, 3).orElseThrow());
		assertEquals(Shot.flying(0, 8 - 2 * 1.6, 0, -1.6, 2, 4), coming.after(here, 5).orElseThrow(), "it is in the air by then");
	}

	@Test
	void oneThatHasGotToThePlayerByThenIsNoneToGetAwayFrom() {
		At here = new At(0, 0);
		assertTrue(flying(0).after(here, 3).isPresent());
		assertTrue(flying(0).after(here, 4).isEmpty());
		Shot beside = Shot.flying(0, 1, 0, -1.6, 9, 4);
		assertEquals(beside, beside.after(here, 0).orElseThrow(), "but now it still matters");
	}

	@Test
	void aCrossbowThatIsLoadedAtFirstSightCanShootAtOnce() {
		assertEquals(19, Shot.loadedFor(null, true, 19));
		assertEquals(0, Shot.loadedFor(null, false, 19));
		assertEquals(1, Shot.loadedFor(0, true, 19), "the player has seen it load");
		assertEquals(2, Shot.loadedFor(1, true, 19));
		assertEquals(0, Shot.loadedFor(25, false, 19), "it has shot");
	}

	private static Path path(IntFunction<At> at) {
		return new Path(at.apply(0), IntStream.rangeClosed(1, 12).mapToObj(at).toList());
	}

	private static Shot flying(double x) {
		return Shot.flying(x, 8, 0, -1.6, 9, 4);
	}
}
