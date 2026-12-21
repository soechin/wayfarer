package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CompassTest {
	@Test
	void namesTheEightPointsWithNorthAsMinusZ() {
		assertEquals("n", Compass.toward(0, -1));
		assertEquals("ne", Compass.toward(1, -1));
		assertEquals("e", Compass.toward(1, 0));
		assertEquals("se", Compass.toward(1, 1));
		assertEquals("s", Compass.toward(0, 1));
		assertEquals("sw", Compass.toward(-1, 1));
		assertEquals("w", Compass.toward(-1, 0));
		assertEquals("nw", Compass.toward(-1, -1));
	}

	@Test
	void picksTheNearestPoint() {
		assertEquals("n", Compass.toward(0.4, -1));
		assertEquals("ne", Compass.toward(0.5, -1));
		assertEquals("n", Compass.toward(-0.4, -1));
		assertEquals("e", Compass.toward(10, 1));
	}

	@Test
	void noHorizontalLengthIsHere() {
		assertEquals("here", Compass.toward(0, 0));
	}
}
