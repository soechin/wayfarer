package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Pos;
import wayfarer.core.sailing.WaterSearch.Gain;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Whole ways with the boat as {@link Boat} foresees it. */
class HelmsmanTest {
	/** Derived: to get to top speed and to come to rest again takes 18 ticks more than the way at top speed, and to turn around as many. The rest is for the exact place. */
	private static final int START_AND_END = 60;

	private static Boat resting(Pos corner, double yaw) {
		return new Boat(corner.x(), corner.z(), yaw, 0, 0, 0);
	}

	private static Voyage find(Sea sea, Pos start, Goal target) {
		return WaterSearch.find(sea, sea.land(), List.of(new Voyage.Start(start, null, 0)), target, Gain.afloat(Double.POSITIVE_INFINITY)).voyage();
	}

	private static boolean isOver(Helmsman helmsman, Voyage voyage, Boat boat) {
		return voyage.shore() == null ? helmsman.isThere(boat) : helmsman.isAshore(boat);
	}

	/** Rows all of it, and checks that the boat is nowhere where it must not be; answers how many ticks it took. */
	private static int sail(Sea sea, Pos start, double yaw, Goal target) {
		Voyage voyage = find(sea, start, target);
		assertNotNull(voyage, "there is a way");
		Helmsman helmsman = new Helmsman(voyage);
		Boat boat = resting(start, yaw);
		Keys pressed = Keys.NONE;
		for (int tick = 0; tick < 1000; tick++) {
			if (isOver(helmsman, voyage, boat)) return tick;
			Keys next = helmsman.next(boat, pressed, sea);
			assertNotNull(next, "the way is there");
			boat = boat.next(pressed, sea, 0);
			pressed = next;
			assertTrue(boat.in(0).map(sea::at).noneMatch(water -> water == Water.NEVER || water == Water.UNKNOWN), "in danger at " + boat);
		}
		throw new AssertionError("does not get to the end of " + voyage + " but only to " + boat);
	}

	private static void assertQuick(int blocks, int ticks) {
		assertTrue(ticks <= blocks * Boat.TICKS + START_AND_END, "took " + ticks + " ticks for " + blocks + " blocks");
	}

	@Test
	void straightOverARiver() {
		assertQuick(26, sail(Sea.open(20, 30), new Pos(10, 0, 2), 0, new Goal(10, null, 40)));
	}

	@Test
	void turnsAroundFirstWhenItLooksTheOtherWay() {
		assertQuick(26, sail(Sea.open(20, 30), new Pos(10, 0, 2), 180, new Goal(10, null, 40)));
		assertQuick(26, sail(Sea.open(20, 30), new Pos(10, 0, 2), 90, new Goal(10, null, 40)));
	}

	@Test
	void aroundAnIsland() {
		Sea sea = Sea.of(
			"HHHHHHHHHHHHHHHHHHHH",
			"H~~~~~~~~~~~~~~~~~~H",
			"H~~~~~~~~~~~~~~~~~~H",
			"H~~~~~~~~~~~~~~~~~~H",
			"H~~~~HHHHHHHHHH~~~~H",
			"H~~~~HHHHHHHHHH~~~~H",
			"H~~~~~~~~~~~~~~~~~~H",
			"H~~~~~~~~~~~~~~~~~~H",
			"####################");
		assertQuick(20, sail(sea, new Pos(10, 0, 2), 0, new Goal(10, null, 20)));
	}

	/** The bends make it stop and turn on the spot. */
	@Test
	void throughTheBendsOfACanalOfTwoBlocks() {
		Sea sea = Sea.of(
			"HHHHHHHHHHHHHHHHHHHH",
			"H~~HHHHHHHHHHHHHHHHH",
			"H~~HHHHHHHHHHHHHHHHH",
			"H~~HHHHHHHHHHHHHHHHH",
			"H~~~~~~~~~~HHHHHHHHH",
			"H~~~~~~~~~~HHHHHHHHH",
			"HHHHHHHHH~~HHHHHHHHH",
			"HHHHHHHHH~~HHHHHHHHH",
			"HHHHHHHHH~~~~~~~~HHH",
			"HHHHHHHHH~~~~~~~~HHH",
			"HHHHHHHHHHHHHHH##HHH");
		assertTrue(sail(sea, new Pos(2, 0, 2), 180, new Goal(16, null, 10)) < 250);
	}

	@Test
	void doesNotGlideIntoABubbleColumn() {
		Sea gap = Sea.of(
			"HHHHHHHHHHHHHHHHHHHH",
			"H~~~~~~~~~~~~~~~~~~H",
			"H~~~~~~~~~~~~~~~~~~H",
			"H~~~~~~~~~~~~~~~~~~H",
			"H!!!!!!!!!~~!!!!!!!H",
			"H~~~~~~~~~~~~~~~~~~H",
			"H~~~~~~~~~~~~~~~~~~H",
			"####################");
		assertTrue(sail(gap, new Pos(3, 0, 2), 0, new Goal(3, null, 60)) < 250);
	}

	/** It rests so near to one that it has to turn first, by which it gets no nearer. */
	@Test
	void getsAwayFromTheEdgeOfOne() {
		Sea sea = Sea.of(
			"HHHHHH",
			"H~~~~H",
			"H~~~~H",
			"H~~!~H",
			"H~~!~H",
			"H~~!~H",
			"H~~~~H",
			"H##HHH");
		Voyage voyage = find(sea, new Pos(2, 0, 2), new Goal(2, null, 20));
		Helmsman helmsman = new Helmsman(voyage);
		Boat boat = new Boat(2.3, 4, -3, 0, 0, 0);
		assertFalse(helmsman.next(boat, Keys.NONE, sea) == Keys.NONE);
	}

	/** At the edge of one, such as where somebody has got into a boat, and whichever way it looks. */
	@Test
	void getsOutOfOneInWhichItIsAlready() {
		Sea sea = Sea.of(
			"HHHHHHHHHHHH",
			"H!!~~~~~~~~H",
			"H!!~~~~~~~~H",
			"H!!~~~~~~~~H",
			"H!!~~~~~~~~H",
			"H!!~~~~~~~~H",
			"H!!~~~~~~~~H",
			"HHHHHHH##HHH");
		for (double x = 3.1; x < 3.7; x += 0.1) {
			for (int yaw = 0; yaw < 360; yaw += 45) {
				Boat boat = new Boat(x, 3.5, yaw, 0, 0, 0);
				Voyage voyage = WaterSearch.find(sea, sea.land(), Launch.afloat(boat, 0), new Goal(7, null, 20), Gain.afloat(Double.POSITIVE_INFINITY)).voyage();
				Helmsman helmsman = new Helmsman(voyage);
				Keys pressed = Keys.NONE;
				int ticks = 0;
				while (!helmsman.isAshore(boat)) {
					assertTrue(++ticks < 200, "still at " + boat);
					Keys next = helmsman.next(boat, pressed, sea);
					assertNotNull(next, "it goes on from " + boat);
					boat = boat.next(pressed, sea, 0);
					pressed = next;
				}
			}
		}
	}

	@Test
	void comesToRestOnTheWaterAtTheTarget() {
		assertQuick(20, sail(Sea.open(40, 40), new Pos(5, 0, 5), 0, new Goal(5, null, 25)));
	}

	@Test
	void doesNotGlideOutOfWhatIsLoaded() {
		String row = "~".repeat(40);
		assertQuick(38, sail(Sea.of(row, row, row), new Pos(1, 0, 1), -90, new Goal(500, null, 1)));
	}

	/** Pushed by a mob, for example. */
	@Test
	void rowsBackWhenItGlidesTooFar() {
		String row = "~".repeat(40);
		Sea sea = Sea.of(row, row, row);
		Helmsman helmsman = new Helmsman(find(sea, new Pos(1, 0, 1), new Goal(500, null, 1)));
		assertEquals(-1, helmsman.next(new Boat(36, 1, -90, 0.4, 0, 0), Keys.NONE, sea).ahead());
	}

	/** Lakes with islands, bubble columns and lily pads all over them. The seed is fixed, so they are always the same. */
	@Test
	void findsItsWayOnAnyLake() {
		Random random = new Random(7);
		int sailed = 0;
		while (sailed < 60) {
			char[][] map = new char[30][30];
			for (char[] row : map) Arrays.fill(row, '~');
			for (int i = random.nextInt(5, 30); i > 0; i--) {
				char kind = "H##!!o".charAt(random.nextInt(6));
				int x = random.nextInt(30);
				int z = random.nextInt(30);
				for (int dz = random.nextInt(7); dz >= 0; dz--) for (int dx = random.nextInt(7); dx >= 0; dx--) if (x + dx < 30 && z + dz < 30) map[z + dz][x + dx] = kind;
			}
			for (int i = 0; i < 30; i++) map[i][0] = map[i][29] = map[0][i] = map[29][i] = 'H';
			Sea lake = Sea.of(Arrays.stream(map).map(String::new).toArray(String[]::new));
			Pos start = new Pos(random.nextInt(2, 28), 0, random.nextInt(2, 28));
			Goal target = new Goal(random.nextInt(30), null, random.nextInt(30));
			double yaw = random.nextInt(360);
			if (!lake.carries(start) || find(lake, start, target) == null) continue;
			sail(lake, start, yaw, target);
			sailed++;
		}
	}

	@Test
	void saysWhenItCannotGetBackOntoTheWay() {
		Sea sea = Sea.of(
			"HHHHHHHHH",
			"H~~~H~~~H",
			"H~~~H~~~H",
			"H~~~H~~~H",
			"H##HHHHHH");
		Helmsman helmsman = new Helmsman(find(sea, new Pos(2, 0, 2), new Goal(2, null, 20)));
		assertNull(helmsman.next(resting(new Pos(7, 0, 2), 0), Keys.NONE, sea));
	}

	@Test
	void goesBackToWhereItLeftTheWay() {
		Sea sea = Sea.of(
			"HHHHHHHHHH",
			"H~~~~~~~~H",
			"H~~~~~~~~H",
			"H~~~~~~~~H",
			"H~~~HHHHHH",
			"H~~~HHHHHH",
			"H##HHHHHHH");
		Helmsman helmsman = new Helmsman(find(sea, new Pos(2, 0, 2), new Goal(2, null, 20)));
		assertNotNull(helmsman.next(resting(new Pos(2, 0, 3), 0), Keys.NONE, sea));
		int before = helmsman.toward();
		assertNotNull(helmsman.next(resting(new Pos(8, 0, 2), 0), Keys.NONE, sea));
		assertTrue(helmsman.toward() < before);
	}

	@Test
	void comesBackToTheShoreThatItWasPushedAwayFrom() {
		Sea sea = Sea.open(20, 20);
		Voyage voyage = find(sea, new Pos(10, 0, 17), new Goal(10, null, 80));
		Helmsman helmsman = new Helmsman(voyage);
		helmsman.next(resting(voyage.last(), 0), Keys.NONE, sea);
		assertTrue(helmsman.left(resting(voyage.last(), 0)) > 1, "to the middle of the block on the shore");
		assertTrue(helmsman.pushes());
		assertEquals(Keys.FORWARD, helmsman.next(resting(new Pos(10, 0, 14), 0), Keys.NONE, sea));
		assertEquals(4, helmsman.left(resting(new Pos(10, 0, 14), 0)), 1e-9, "to the last corner");
		assertFalse(helmsman.pushes());
	}

	@Test
	void saysHowFarItStillIs() {
		Sea sea = Sea.open(20, 60);
		Helmsman helmsman = new Helmsman(find(sea, new Pos(10, 0, 2), new Goal(10, null, 80)));
		assertEquals(56, helmsman.left(resting(new Pos(10, 0, 2), 0)), 1e-9);
		helmsman.next(resting(new Pos(10, 0, 12), 0), Keys.NONE, sea);
		assertEquals(46, helmsman.left(resting(new Pos(10, 0, 12), 0)), 1e-9);
		assertEquals(26, helmsman.toward(), "16 blocks ahead at most");
	}

	/** Vanilla: they come to stand 1.27 blocks beside the middle of the boat. */
	@Test
	void getsOutOnlyWhereThatIsOnTheShore() {
		Voyage voyage = find(Sea.open(20, 20), new Pos(10, 0, 18), new Goal(10, null, 80));
		assertEquals(new Pos(10, 1, 19), voyage.shore());
		Helmsman helmsman = new Helmsman(voyage);
		assertTrue(helmsman.isAshore(new Boat(10.5, 18.3, 0, 0, 0, 0)));
		assertTrue(helmsman.isAshore(new Boat(10.2, 18.3, 90, 0, 0, 0)), "it lies along the shore");
		assertFalse(helmsman.isAshore(new Boat(10.5, 17.5, 0, 0, 0, 0)), "too far away from it");
		assertFalse(helmsman.isAshore(new Boat(8.5, 18.3, 0, 0, 0, 0)), "beside another block of it");
		assertFalse(helmsman.isAshore(new Boat(10.5, 18.3, 170, 0, 0, 0)), "nobody can look so far behind them");
		assertFalse(helmsman.isAshore(new Boat(10.5, 18.3, 0, 0.2, 0, 0)), "still on the move");
		assertEquals(0, helmsman.yawAshore(new Boat(10.5, 18.3, 170, 0, 0, 0)), 1e-9);
	}

	/** One who jumps from the top of a boat comes 0.78 blocks forward before they are lower than the bank, so from 1.6 blocks away they fall back onto the boat. */
	@Test
	void getsOutBelowAHighBankOnlyWhereTheBoatTouchesIt() {
		Sea sea = Sea.of("HHHHHHHH", "H~~~~~~H", "H~~~~~~H", "H~~~~~~H", "H~~~~~~H", "HHHHHHHH");
		Voyage voyage = find(sea, new Pos(4, 0, 2), new Goal(4, null, 80));
		assertEquals(new Pos(4, 2, 5), voyage.shore());
		Helmsman helmsman = new Helmsman(voyage);
		assertFalse(helmsman.isAshore(new Boat(4.2, 3.9, 0, 0, 0, 0)), "too far away to jump, but near enough for a lower bank");
		assertTrue(helmsman.isAshore(new Boat(4.2, 4.3, 0, 0, 0, 0)), "right beside it");
		for (int yaw = 0; yaw < 360; yaw += 45) sail(sea, new Pos(4, 0, 4), yaw, new Goal(4, null, 80));
	}

	@Test
	void aTargetOnTheWaterHasNoShore() {
		Helmsman helmsman = new Helmsman(find(Sea.open(20, 20), new Pos(10, 0, 5), new Goal(10, null, 10)));
		assertFalse(helmsman.isAshore(resting(new Pos(10, 0, 10), 0)));
		assertTrue(helmsman.isThere(resting(new Pos(10, 0, 10), 0)));
		assertFalse(helmsman.isThere(resting(new Pos(10, 0, 5), 0)));
	}
}
