package wayfarer.core.shooting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FlightTest {
	@Test
	void leavesTheBowWhereThePlayerLooks() {
		check(new Flight(1, 2, 3, 0, 0, 3), Flight.loosed(1, 2, 3, 0, 0), "south");
		check(new Flight(1, 2, 3, -3, 0, 0), Flight.loosed(1, 2, 3, 90, 0), "west");
		check(new Flight(1, 2, 3, 0, 3, 0), Flight.loosed(1, 2, 3, 0, -90), "up");
		check(new Flight(1, 2, 3, 0, -1.5, 3 * Math.sqrt(0.75)), Flight.loosed(1, 2, 3, 0, 30), "down to the south");
	}

	@Test
	void movesOnAndThenGetsSlowerAndFalls() {
		Flight first = Flight.loosed(0, 10, 0, 0, 0).next(false);
		check(new Flight(0, 10, 3, 0, -0.05, 2.97), first, "after a tick");
		check(new Flight(0, 9.95, 5.97, 0, -0.0995, 2.9403), first.next(false), "after two");
	}

	@Test
	void getsMuchSlowerInWater() {
		check(new Flight(0, 10, 3, 0, -0.05, 1.8), Flight.loosed(0, 10, 0, 0, 0).next(true), "after a tick");
	}

	private static void check(Flight expected, Flight arrow, String when) {
		assertEquals(expected.x(), arrow.x(), 1e-9, when);
		assertEquals(expected.y(), arrow.y(), 1e-9, when);
		assertEquals(expected.z(), arrow.z(), 1e-9, when);
		assertEquals(expected.vx(), arrow.vx(), 1e-9, when);
		assertEquals(expected.vy(), arrow.vy(), 1e-9, when);
		assertEquals(expected.vz(), arrow.vz(), 1e-9, when);
	}
}
