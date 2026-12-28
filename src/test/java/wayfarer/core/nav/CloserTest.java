package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CloserTest {
	private static final Pos PLACE = new Pos(-1, 0, 2);
	/** Rounding errors. */
	private static final double EXACT = 1e-9;

	@Test
	void theClosestIsWhereTheWholeBodyIsStillInThePlace() {
		assertEquals(-0.3, Closer.closest(-1, 1.9), EXACT);
		assertEquals(-0.7, Closer.closest(-1, -3), EXACT);
		assertEquals(-0.6, Closer.closest(-1, -0.6), EXACT, "right in front of it");
	}

	@Test
	void looksTowardTheClosestPointAndNotTowardTheThingItself() {
		assertEquals(-90, Closer.yaw(at(-0.7, 2.7, 0, 0), PLACE, 1.9, 5), 1e-3, "east, because it is as far south as it gets");
		assertEquals(-45, Closer.yaw(at(-0.7, 2.3, 0, 0), PLACE, 1.9, 5), 1e-3);
	}

	@Test
	void letsGoOnceItSlidesThere() {
		assertFalse(Float.isNaN(Closer.yaw(at(-0.4, 2.5, 0, 0), PLACE, 1.9, 2.5)));
		assertTrue(Float.isNaN(Closer.yaw(at(-0.4, 2.5, 0.03, 0), PLACE, 1.9, 2.5)));
	}

	@Test
	void isThereOnlyAtRest() {
		assertFalse(Closer.isThere(at(-0.4, 2.5, 0.03, 0), PLACE, 1.9, 2.5), "still slides there");
		assertFalse(Closer.isThere(at(-0.4, 2.5, 0, 0), PLACE, 1.9, 2.5), "stands too far away");
		assertTrue(Closer.isThere(at(-0.34, 2.5, 0, 0), PLACE, 1.9, 2.5));
	}

	/** Tick by tick, from many points of the place toward a corner of it, with the speed of a player who sneaks. */
	@Test
	void comesToRestAsCloseAsItSaysAndInsideThePlace() {
		double push = 0.3 * Body.push(true, Body.MOVEMENT_SPEED, Body.FRICTION);
		for (int start = 0; start < 100; start++) {
			Motion m = at(-0.7 + 0.004 * start, 2.3 + 0.004 * (start * 37 % 100), 0, 0);
			String from = "from " + m.x() + " " + m.z();
			for (int ticks = 0; !Closer.isThere(m, PLACE, 3, 7); ticks++) {
				assertTrue(ticks < 40, from);
				double yaw = Math.toRadians(Closer.yaw(m, PLACE, 3, 7));
				double vx = m.vx() - (Double.isNaN(yaw) ? 0 : Math.sin(yaw) * push);
				double vz = m.vz() + (Double.isNaN(yaw) ? 0 : Math.cos(yaw) * push);
				boolean stops = Math.hypot(vx, vz) * m.keep() < Body.MIN_SPEED;
				m = at(m.x() + vx, m.z() + vz, stops ? 0 : vx * m.keep(), stops ? 0 : vz * m.keep());
				assertTrue(m.isInside(PLACE), from);
			}
			// Where vanilla stops them early, they are a little farther away.
			assertEquals(0, Math.hypot(-0.3 - m.x(), 2.7 - m.z()), Closer.SHORT + Body.MIN_SPEED / (1 - m.keep()), from);
		}
	}

	private static Motion at(double x, double z, double vx, double vz) {
		return new Motion(x, 0, z, vx, 0, vz, true, false, Body.push(true, Body.MOVEMENT_SPEED, Body.FRICTION), Body.keep(true, Body.FRICTION));
	}
}
