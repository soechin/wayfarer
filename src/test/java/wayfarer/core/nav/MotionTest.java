package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player starts in the middle of the block and keeps half its speed each tick, so it slides twice its speed. */
class MotionTest {
	private static final Pos BLOCK = new Pos(0, 1, 0);

	@Test
	void slidesOnUntilTheSpeedIsGone() {
		assertEquals(0.4, sliding(0.2, 0).coast(), 1e-9);
		assertEquals(1, sliding(0.3, -0.4).coast(), 1e-9, "a speed of 0.5");
	}

	@Test
	void restsInTheBlockUnlessItSlidesOut() {
		assertTrue(sliding(0.2, -0.2).restsIn(BLOCK));
		assertFalse(sliding(0.3, 0).restsIn(BLOCK), "east");
		assertFalse(sliding(-0.3, 0).restsIn(BLOCK), "west");
		assertFalse(sliding(0, 0.3).restsIn(BLOCK), "south");
		assertFalse(sliding(0, -0.3).restsIn(BLOCK), "north");
	}

	@Test
	void restDepthIsMeasuredFromTheSideItCameThrough() {
		Motion m = sliding(0.1, 0.05); // rests at x 0.7, z 0.6
		assertEquals(0.7, m.restDepth(new Pos(-1, 1, 0), BLOCK), 1e-9, "from the west");
		assertEquals(0.3, m.restDepth(new Pos(1, 1, 0), BLOCK), 1e-9, "from the east");
		assertEquals(0.6, m.restDepth(new Pos(0, 1, -1), BLOCK), 1e-9, "from the north");
		assertEquals(0.4, m.restDepth(new Pos(0, 1, 1), BLOCK), 1e-9, "from the south");
	}

	@Test
	void excessIsTheSpeedThatTakesTheBodyOverTheSide() {
		assertEquals(0, sliding(0.05, 0).excessX(BLOCK), "the body stays in");
		assertEquals(0.2, sliding(0.2, 0).excessX(BLOCK), "east");
		assertEquals(-0.2, sliding(-0.2, 0).excessX(BLOCK), "west");
		assertEquals(0, sliding(0, 0.05).excessZ(BLOCK), "the body stays in");
		assertEquals(0.2, sliding(0, 0.2).excessZ(BLOCK), "south");
		assertEquals(-0.2, sliding(0, -0.2).excessZ(BLOCK), "north");
	}

	private static Motion sliding(double vx, double vz) {
		return new Motion(BLOCK, 0.5, 0.5, vx, vz, true, false, 0.1, 0.5);
	}
}
