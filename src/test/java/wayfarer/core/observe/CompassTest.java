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

	@Test
	void matchesMinecraftYaw() {
		// Entity.calculateViewVector: x = -sin(yaw), z = cos(yaw); yaw 0 looks south, 90 west, 180 north, -90 east.
		assertEquals("s", facing(0));
		assertEquals("w", facing(90));
		assertEquals("n", facing(180));
		assertEquals("e", facing(-90));
		assertEquals("ne", facing(-135));
	}

	private static String facing(double yaw) {
		double r = Math.toRadians(yaw);
		return Compass.toward(-Math.sin(r), Math.cos(r));
	}
}
