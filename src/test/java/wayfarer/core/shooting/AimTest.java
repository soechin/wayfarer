package wayfarer.core.shooting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AimTest {
	@Test
	void getsAnArrowThereNearAndFarUpAndDown() {
		checkGetsThere(0, 0, 10);
		checkGetsThere(-20, 5, 0);
		checkGetsThere(30, -12, -25);
		checkGetsThere(43, 38, 0);
		checkGetsThere(0, 0, Aim.FARTHEST);
		checkGetsThere(3, -40, 4);
		checkGetsThere(-1, 30, 1);
	}

	@Test
	void takesTheFlattestWay() {
		assertTrue(Aim.at(0, 0, 40).pitch() > -10, "not high up and down again");
		assertEquals(3, Aim.at(0, 0, 8).ticks());
	}

	@Test
	void shootsBesideTheMiddleOfWhatIsRightAboveOrBelow() {
		assertTrue(Aim.at(0, 20, 0).pitch() < -89);
		assertTrue(Aim.at(0, -20, 0).pitch() > 89);
	}

	@Test
	void knowsWhatIsTooFarAway() {
		assertNull(Aim.at(40, 150, 0));
		assertNull(Aim.at(400, 0, 0));
	}

	private static void checkGetsThere(double x, double y, double z) {
		Aim aim = Aim.at(x, y, z);
		Flight arrow = Flight.loosed(0, 0, 0, aim.yaw(), aim.pitch());
		for (int t = 1; t < aim.ticks(); t++) arrow = arrow.next(false);
		double speed = Math.sqrt(arrow.vx() * arrow.vx() + arrow.vy() * arrow.vy() + arrow.vz() * arrow.vz());
		double along = ((x - arrow.x()) * arrow.vx() + (y - arrow.y()) * arrow.vy() + (z - arrow.z()) * arrow.vz()) / speed;
		double miss = Math.hypot(Math.hypot(x - arrow.x() - along * arrow.vx() / speed, y - arrow.y() - along * arrow.vy() / speed),
			z - arrow.z() - along * arrow.vz() / speed);
		assertTrue(along >= 0 && along <= speed, "in the last tick it passes the point at " + x + "," + y + "," + z);
		assertEquals(0, miss, 1e-4);
	}
}
