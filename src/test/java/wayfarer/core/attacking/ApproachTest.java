package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Stride.At;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApproachTest {
	private static final At HERE = new At(0, 0);
	private final Approach approach = new Approach(Approach.EVER);

	@Test
	void whoeverIsNearerThanEverBeforeComes() {
		assertTrue(comes(5));
		assertTrue(comes(4.9));
		assertTrue(comes(4.8));
	}

	@Test
	void whoeverStandsOrGoesAwayDoesNot() {
		comes(5);
		assertFalse(comes(5));
		assertFalse(comes(5.5));
	}

	/** Each second step leads nearer than the one before, but never nearer than at first. */
	@Test
	void whoeverGoesBackAndForthDoesNot() {
		comes(5);
		for (int i = 0; i < 10; i++) {
			assertFalse(comes(5.3));
			assertFalse(comes(5));
		}
		assertTrue(comes(4.9));
	}

	@Test
	void whoeverComesBackAfterAWhileDoes() {
		Approach mob = new Approach(3);
		for (double far : new double[]{3, 4, 5, 5.5}) mob.comes(new At(far, 0), HERE, false);
		assertFalse(mob.comes(new At(5, 0), HERE, false), "it was as near 3 ticks ago");
		assertTrue(mob.comes(new At(4.9, 0), HERE, false), "that it was nearer still is longer ago");
	}

	/** The other one comes, and goes away again. */
	@Test
	void whoeverStandsDoesNotWhereverTheOtherGoes() {
		At place = new At(5, 0);
		approach.comes(place, HERE, false);
		assertFalse(approach.comes(place, new At(3, 0), false));
		assertFalse(approach.comes(place, new At(-3, 0), false));
	}

	/** They follow one who goes away faster. */
	@Test
	void whoeverFollowsComes() {
		approach.comes(new At(5, 0), HERE, false);
		assertTrue(approach.comes(new At(4.8, 0), new At(-0.3, 0), false));
		assertTrue(approach.comes(new At(4.6, 0), new At(-0.6, 0), false));
	}

	@Test
	void whoeverWasThrownAwayComesAgainFromThere() {
		comes(3);
		assertFalse(thrown(4));
		assertFalse(thrown(5));
		assertTrue(comes(4.9));
	}

	@Test
	void whoeverAHitDoesNotMoveDoesNotCome() {
		comes(3);
		assertFalse(thrown(3));
		assertFalse(comes(3));
	}

	@Test
	void countsForHowLongTheyHaveNotCome() {
		comes(5);
		comes(5);
		comes(5.2);
		assertEquals(2, approach.still());
		comes(4.9);
		assertEquals(0, approach.still());
	}

	@Test
	void whoeverAHitThrowsDoesNotStand() {
		comes(3);
		for (double far : new double[]{3.3, 3.5, 3.6}) thrown(far);
		assertEquals(0, approach.still());
		comes(3.6);
		thrown(3.9);
		assertEquals(1, approach.still(), "nor does it come");
	}

	private boolean thrown(double far) {
		return approach.comes(new At(far, 0), HERE, true);
	}

	private boolean comes(double far) {
		return approach.comes(new At(far, 0), HERE, false);
	}
}
