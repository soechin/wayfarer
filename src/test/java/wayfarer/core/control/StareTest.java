package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.Stare.Eyes;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player looks to the south, where z grows. */
class StareTest {
	private static final float SOUTH = 0;
	/** Vanilla: how much higher the eyes of an enderman are than those of a player on the same ground (2.55 and 1.62). */
	private static final double HIGHER = 0.93;

	@Test
	void aLookThatMeetsNoEyesStaysAsItIs() {
		assertEquals(12.5f, Stare.pitch(SOUTH, 12.5f, List.of()));
		assertEquals(0, Stare.pitch(SOUTH, 0, List.of(ahead(5))), "above the look on level ground");
		assertEquals(0, Stare.pitch(90, 0, List.of(ahead(30))), "to the west");
		assertEquals(0, Stare.pitch(180, 0, List.of(ahead(30))), "away from it");
	}

	/** On level ground, from about 17 blocks away on. */
	@Test
	void aLookAheadGoesBelowTheEyesOfOneFarAway() {
		for (int away : new int[] {20, 30, 64}) {
			float pitch = Stare.pitch(SOUTH, 0, List.of(ahead(away)));
			assertTrue(pitch > 0 && pitch <= 3, away + " blocks away: " + pitch);
			assertTrue(angle(pitch, ahead(away)) > vanilla(away), "still at " + away);
		}
	}

	@Test
	void aLookRightIntoTheEyesGoesAsFarAsItHasTo() {
		for (int away : new int[] {2, 10, 40}) {
			Eyes eyes = new Eyes(0, 0, away);
			float pitch = Stare.pitch(SOUTH, 0, List.of(eyes));
			double least = 1.4 * vanilla(away);
			assertTrue(pitch >= least && pitch <= least + 1.1, away + " blocks away: " + pitch);
		}
	}

	@Test
	void theLookGoesUpWhenThatIsNearer() {
		assertTrue(Stare.pitch(SOUTH, 0, List.of(new Eyes(0, 0, 20), new Eyes(0, -1.5, 20))) < 0, "another one is lower");
		assertTrue(Stare.pitch(SOUTH, 90, List.of(new Eyes(0, -3, 0))) < 90, "nothing is lower than straight down");
		assertTrue(Stare.pitch(SOUTH, -90, List.of(new Eyes(0, 3, 0))) > -90, "nor higher than straight up");
	}

	@Test
	void whereAllLooksMeetSomeItStays() {
		List<Eyes> everywhere = IntStream.rangeClosed(-90, 90).mapToObj(Math::toRadians).map(up -> new Eyes(0, Math.sin(up), Math.cos(up))).toList();
		assertEquals(7, Stare.pitch(SOUTH, 7, everywhere));
	}

	private static Eyes ahead(double away) {
		return new Eyes(0, HIGHER, away);
	}

	/** How many degrees the look is beside these eyes. */
	private static double angle(float pitch, Eyes eyes) {
		return pitch + Math.toDegrees(Math.atan2(eyes.y(), eyes.z()));
	}

	/** Vanilla: from how many degrees on it does not get angry. */
	private static double vanilla(double away) {
		return Math.toDegrees(Math.acos(1 - 0.025 / away));
	}
}
