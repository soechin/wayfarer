package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TripTest {
	private final Trip trip = Trip.begin(new Pos(0, 60, 0), new Pos(-6, 70, 8));

	@Test
	void whatIsLeftIsTheLongerOfTheWayToTheSideAndTheWayUpOrDown() {
		assertEquals(14, trip.left(new Pos(0, 60, 0)));
		assertEquals(20, trip.left(new Pos(0, 50, 0)));
		assertEquals(20, trip.left(new Pos(0, 90, 0)));
	}

	@Test
	void remembersHowCloseItHasCome() {
		assertEquals(14, trip.closest(), "where it begins");
		Trip closer = trip.at(new Pos(-6, 70, 0));
		assertEquals(8, closer.closest());
		assertEquals(8, closer.at(new Pos(0, 60, 0)).closest(), "on a detour");
	}
}
