package wayfarer.core.penning;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GateTest {
	private static final double EXACT = 1e-9;
	private static final double PLAYER = 0.3;
	private static final double COW = 0.45;
	private static final double CHICKEN = 0.2;
	/** The pen is south of it. */
	private static final Gate GATE = new Gate(new Pos(0, 1, 0), new Pos(0, 0, 1));
	/** The pen is west of it. */
	private static final Gate WEST = new Gate(new Pos(5, 1, 5), new Pos(-1, 0, 0));

	/** Somebody so far past the middle of the gate and so far beside its middle line. */
	private static Footprint at(double depth, double aside, double half) {
		return new Footprint(0.5 + aside, 1, 0.5 + depth, half);
	}

	private static Footprint above(double depth, double y, double half) {
		return new Footprint(0.5, y, 0.5 + depth, half);
	}

	@Test
	void hasAPlaceOnEachSide() {
		assertEquals(new Pos(0, 1, 1), GATE.inside());
		assertEquals(new Pos(0, 1, -1), GATE.outside());
		assertEquals(new Pos(4, 1, 5), WEST.inside());
		assertEquals(new Pos(6, 1, 5), WEST.outside());
	}

	@Test
	void theDepthCountsFromItsMiddleIntoThePen() {
		assertEquals(2, GATE.depth(0.5, 2.5), EXACT);
		assertEquals(-2, GATE.depth(3.5, -1.5), EXACT);
		assertEquals(2, WEST.depth(3.5, 5.5), EXACT);
		assertEquals(-2, WEST.depth(7.5, 9.5), EXACT);
	}

	@Test
	void whoStandsInTheBlockBeforeItGetsStraightToIt() {
		assertTrue(GATE.isBefore(at(1, 0, PLAYER), true));
		assertTrue(GATE.isBefore(at(-1, 0, PLAYER), false));
		assertFalse(GATE.isBefore(at(1, 0, PLAYER), false), "on the other side");
		assertFalse(GATE.isBefore(at(1.3, 0, PLAYER), true), "too far");
		assertTrue(GATE.isBefore(at(1, 0.19, PLAYER), true));
		assertFalse(GATE.isBefore(at(1, 0.21, PLAYER), true), "with the shoulder at a post");
		assertFalse(GATE.isBefore(above(1, 3, PLAYER), true), "above it");
		assertTrue(WEST.isBefore(new Footprint(4.5, 1, 5.6, PLAYER), true));
		assertFalse(WEST.isBefore(new Footprint(4.5, 1, 5.8, PLAYER), true));
	}

	@Test
	void nobodyGetsPastWhoTouchesItInItsMiddle() {
		assertTrue(GATE.isSnug(at(0.425, 0, PLAYER)));
		assertTrue(GATE.isSnug(at(-0.47, -0.14, PLAYER)));
		assertFalse(GATE.isSnug(at(0.48, 0, PLAYER)), "a step away from it");
		assertFalse(GATE.isSnug(at(0.425, 0.16, PLAYER)), "beside its middle");
		assertFalse(GATE.isSnug(above(0.425, 2.5, PLAYER)), "above it");
	}

	@Test
	void whoWalksUpToItStopsInTimeToStandBeforeThePlanks() {
		assertTrue(GATE.fills(at(0.9, 0, PLAYER)));
		assertFalse(GATE.fills(at(0.91, 0, PLAYER)));
		assertTrue(GATE.fills(at(-0.5, 0.2, PLAYER)));
		assertFalse(GATE.fills(at(-0.5, 0.21, PLAYER)));
		assertFalse(GATE.fills(above(0.5, 2.5, PLAYER)));
	}

	@Test
	void itClosesOnWhoIsInItsPlanks() {
		assertTrue(catches(at(0, 0, COW)));
		assertTrue(catches(at(0.57, 0, COW)));
		assertTrue(catches(at(-0.57, 0, COW)));
		assertFalse(catches(at(0.575, 0, COW)), "touches them");
		assertFalse(catches(at(0, 0.95, COW)), "at the fence beside it");
		assertTrue(catches(at(0, 0.9, COW)));
		assertFalse(catches(above(0, 2.5, COW)), "above it");
	}

	private static boolean catches(Footprint stands) {
		return GATE.catches(stands, stands);
	}

	@Test
	void whoComesTowardItIsInItSoonerThanItCloses() {
		assertTrue(GATE.catches(at(0.8, 0, COW), at(1.1, 0, COW)));
		assertFalse(GATE.catches(at(0.8, 0, COW), at(1, 0, COW)), "too slow");
		assertFalse(GATE.catches(at(0.8, 0, COW), at(0.5, 0, COW)), "goes away from it");
	}

	@Test
	void whomItClosesOnGetsBackIntoThePenFromItsInnerSide() {
		assertTrue(letsIn(at(0.1, 0, COW)), "a corner of its body is in the block behind the gate");
		assertFalse(letsIn(at(0, 0, COW)));
		assertTrue(letsIn(at(0.35, 0, CHICKEN)));
		assertFalse(letsIn(at(0.25, 0, CHICKEN)), "a narrow one has to be deeper in the pen");
		assertFalse(letsIn(at(0.1, 0.6, COW)), "at the fence beside it");
		assertFalse(letsIn(above(0.1, 2.5, COW)));
		assertTrue(GATE.letsIn(at(0.3, 0, COW), at(0.4, 0, COW)));
		assertFalse(GATE.letsIn(at(0.3, 0, COW), at(0.6, 0, COW)), "it goes out and is too far for that when the gate is closed");
		assertTrue(GATE.letsIn(at(0.1, 0, COW), at(-0.3, 0, COW)), "it goes in");
	}

	private static boolean letsIn(Footprint stands) {
		return GATE.letsIn(stands, stands);
	}

	@Test
	void whoStandsRightBehindItIsInTheWayIn() {
		assertTrue(GATE.isBehind(at(1, 0, COW)));
		assertTrue(GATE.isBehind(at(1.5, 0.5, COW)));
		assertFalse(GATE.isBehind(at(1.6, 0, COW)));
		assertFalse(GATE.isBehind(at(1, 0.6, COW)));
		assertFalse(GATE.isBehind(at(-1, 0, COW)), "outside");
		assertFalse(GATE.isBehind(above(1, 2.5, COW)));
	}

	@Test
	void anAnimalRightBeforeItComesInAsSoonAsItOpens() {
		assertTrue(GATE.isAt(at(-1, 0, COW)));
		assertTrue(GATE.isAt(at(-1.5, -0.5, COW)));
		assertTrue(GATE.isAt(at(0, 0, COW)), "in it");
		assertFalse(GATE.isAt(at(-1.6, 0, COW)));
		assertFalse(GATE.isAt(at(-1, -0.6, COW)), "beside it");
		assertFalse(GATE.isAt(above(-1, 2.5, COW)));
	}

	@Test
	void whoWalksAlongItsMiddleLineLooksPastTheGoal() {
		assertEquals(0, GATE.yaw(0.5, -0.5, 0), 1e-4, "south, into the pen");
		assertEquals(180, Math.abs(GATE.yaw(0.5, 2, 0)), 1e-4, "north, out of it");
		assertEquals(90, WEST.yaw(6.5, 5.5, 0), 1e-4, "west");
		assertEquals(Math.toDegrees(Math.atan2(1, 2)), GATE.yaw(1.5, -0.5, 0), 1e-4, "from beside the middle line back to it, a block past the gate");
	}
}
