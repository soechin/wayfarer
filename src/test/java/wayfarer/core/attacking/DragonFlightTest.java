package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Way.Spot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DragonFlightTest {
	/** Where the player stood in a charge of a real dragon, of which this is what was written down 20 ticks after it began. */
	private static final Spot PLAYER = new Spot(30.5, 61, 20.48);
	private static final DragonFlight SEEN = DragonFlight.seen(new Spot(-13.759, 62.991, 2.213), -0.501, -0.06, 0.434, 172.2, -6.1);

	/** It turned around first, and touched the player 60 ticks later. */
	@Test
	void fliesAsARealOneDid() {
		isNear(new Spot(-12.469, 62.051, 10.962), after(20), 1);
		isNear(new Spot(2.368, 61.474, 16.374), after(40), 1);
		isNear(new Spot(22.784, 61.084, 20.807), after(60), 1);
		assertEquals(95.5, after(60).yaw(), 3);
	}

	@Test
	void goesOnStraightWhereNobodyKnowsWhereItWantsToGo() {
		DragonFlight east = DragonFlight.seen(new Spot(0, 70, 0), 1, 0, 0, 90, 0);
		assertEquals(10, east.ahead(10).x(), 1e-9);
		DragonFlight now = east;
		for (int t = 0; t < 20; t++) now = now.next(now.ahead(10));
		assertEquals(0, now.at().z(), 1e-9);
		assertEquals(70, now.at().y(), 1e-9);
		assertTrue(now.at().x() > 15);
	}

	/** Vanilla turns it by less than 50 degrees at once, and straight above or below there is no direction to turn to. */
	@Test
	void turnsAndClimbsNoFasterThanItCan() {
		DragonFlight rests = DragonFlight.seen(new Spot(0, 70, 0), 0, 0, 0, 0, 0);
		assertEquals(-3.5, rests.next(new Spot(0, 70, 50)).yaw(), 1e-9, "to behind it");
		assertEquals(0.3, rests.next(new Spot(1, 170, 0)).at().y() - 70, 1e-9, "far above it");
		DragonFlight up = rests.next(new Spot(0, 73, 0));
		assertEquals(0, up.yaw(), 1e-9);
		assertEquals(0.3, up.at().y() - 70, 1e-9);
	}

	@Test
	void whereItWantsToGoItHardlyMoves() {
		Spot here = new Spot(0, 70, 0);
		assertTrue(DragonFlight.seen(here, 0, 0, 0, 0, 0).next(here).distance(here) < 0.1);
	}

	@Test
	void aDirectionIsTheSameAfterAWholeTurn() {
		assertEquals(-170, DragonFlight.wrap(190), 1e-9);
		assertEquals(170, DragonFlight.wrap(-190), 1e-9);
		assertEquals(-180, DragonFlight.wrap(180), 1e-9);
		assertEquals(10, DragonFlight.wrap(730), 1e-9);
	}

	private static DragonFlight after(int ticks) {
		DragonFlight now = SEEN;
		for (int t = 0; t < ticks; t++) now = now.next(PLAYER);
		return now;
	}

	private static void isNear(Spot expected, DragonFlight actual, double most) {
		assertTrue(actual.distance(expected) <= most, actual.at() + " is " + actual.distance(expected) + " away from " + expected);
	}
}
