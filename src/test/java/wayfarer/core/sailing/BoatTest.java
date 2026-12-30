package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Pos;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The numbers were read off a boat in the game, except where it says something else. */
class BoatTest {
	private static final double SEEN = 1e-4;
	/** Water from 1 to 18 to each side. */
	private static final Sea SEA = Sea.open(20, 20);

	private static Boat resting(double x, double z, double yaw) {
		return new Boat(x, z, yaw, 0, 0, 0);
	}

	private static Boat after(Boat boat, Keys keys, int ticks) {
		Boat now = boat;
		for (int i = 0; i < ticks; i++) now = now.next(keys, SEA, 0);
		return now;
	}

	private static void assertAt(double x, double z, double yaw, Boat boat, String when) {
		assertEquals(x, boat.x(), SEEN, when + ": x");
		assertEquals(z, boat.z(), SEEN, when + ": z");
		assertEquals(yaw, boat.yaw(), SEEN, when + ": yaw");
	}

	@Test
	void getsFasterWithEachTickOfTheForwardKey() {
		Boat boat = resting(5.5, 5.5, 0);
		assertAt(5.5, 5.54, 0, after(boat, Keys.FORWARD, 1), "after 1 tick");
		assertAt(5.5, 5.7244, 0, after(boat, Keys.FORWARD, 3), "after 3 ticks");
		assertAt(5.5, 7.42972, 0, after(boat, Keys.FORWARD, 11), "after 11 ticks");
		assertEquals(0.27448, after(boat, Keys.FORWARD, 11).speed(), SEEN);
	}

	@Test
	void glidesOnWithoutAKey() {
		Boat boat = after(resting(5.5, 5.5, 0), Keys.FORWARD, 12);
		assertAt(5.5, 7.97507, 0, after(boat, Keys.NONE, 1), "after 1 tick");
		assertAt(5.5, 8.77461, 0, after(boat, Keys.NONE, 5), "after 5 ticks");
	}

	/** Derived: 9 times as far as in the last tick. */
	@Test
	void comesToRestWhereItSays() {
		Boat boat = after(resting(5.5, 5.5, 0), Keys.FORWARD_LEFT, 5);
		Boat rests = boat.atRest();
		Boat later = after(boat, Keys.NONE, 200);
		assertAt(later.x(), later.z(), later.yaw(), rests, "at rest");
		assertEquals(0, rests.speed());
	}

	@Test
	void eachTickOfAKeyToTheSideTurnsItMore() {
		Boat boat = resting(5.5, 5.5, 0);
		assertEquals(-1, after(boat, Keys.LEFT, 1).yaw(), SEEN);
		assertEquals(-2.9, after(boat, Keys.LEFT, 2).yaw(), SEEN);
		assertEquals(-5.61, after(boat, Keys.LEFT, 3).yaw(), SEEN);
		assertEquals(1, after(boat, Keys.RIGHT, 1).yaw(), SEEN);
		assertEquals(-Boat.TAP, after(after(boat, Keys.LEFT, 1), Keys.NONE, 200).yaw(), SEEN);
	}

	@Test
	void rowsForwardAndTurnsAtTheSameTime() {
		Boat boat = after(new Boat(5.50818, 5.4331, -29.6395, 0.00001, 0.00184, -0.0401), Keys.FORWARD_RIGHT, 7);
		assertEquals(5.86005, boat.x(), 1e-3);
		assertEquals(6.28821, boat.z(), 1e-3);
		assertEquals(-6.7808, boat.yaw(), 1e-2);
	}

	/** Derived: what goes with a turn alone is an eighth of what goes with the forward key, and backward it is as much. */
	@Test
	void hardlyMovesWithATurnAloneOrBackward() {
		assertEquals(0.005, after(resting(5.5, 5.5, 0), Keys.LEFT, 1).speed(), SEEN);
		Boat back = after(resting(5.5, 5.5, 0), Keys.BACK, 1);
		assertAt(5.5, 5.495, 0, back, "backward");
		assertAt(5.5, 5.495, -1, new Boat(5.5, 5.5, 0, 0, 0, 0).next(Keys.BACK_LEFT, SEA, 0), "backward and to the left");
	}

	@Test
	void theShoreStopsItAndLetsItGoOnAlongIt() {
		Boat boat = after(resting(17, 5, -30.9375), Keys.FORWARD, 40);
		assertEquals(19 - Boat.HALF, boat.x(), SEEN);
		assertEquals(0, boat.vx());
		assertTrue(boat.vz() > 0.33, "goes on along the shore");
		Boat other = after(resting(5, 17, -60), Keys.FORWARD, 40);
		assertEquals(19 - Boat.HALF, other.z(), SEEN);
		assertEquals(0, other.vz());
		assertTrue(other.vx() > 0.3, "goes on along the other shore");
	}

	@Test
	void theShoreBehindStopsItToo() {
		Boat boat = after(resting(5, 1.7, 0), Keys.BACK, 40);
		assertEquals(1 + Boat.HALF, boat.z(), SEEN);
		assertEquals(1 + Boat.HALF, after(resting(1.7, 5, 90), Keys.FORWARD, 40).x(), SEEN);
	}

	@Test
	void isInAllBlocksThatItReachesInto() {
		assertEquals(Set.of(new Pos(4, 0, 4), new Pos(5, 0, 4), new Pos(4, 0, 5), new Pos(5, 0, 5)), resting(5, 5, 0).in(0).collect(Collectors.toSet()));
		assertEquals(9, resting(5.5, 5.5, 0).in(0).count());
	}
}
