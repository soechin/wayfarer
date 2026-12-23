package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EdgeTest {
	private static final Pos BLOCK = new Pos(0, 0, 0);
	private static final Pos EAST = new Pos(1, 0, 0);

	@Test
	void walksOutUntilItComesToRestPastTheEdge() {
		assertEquals(Walker.Keys.BACK, Edge.out(at(0.5, 0), BLOCK, EAST));
		assertEquals(Walker.Keys.BACK, Edge.out(at(1.01, 0), BLOCK, EAST));
		assertEquals(Walker.Keys.NONE, Edge.out(at(1.01, 0.05), BLOCK, EAST), "slides on far enough");
		assertEquals(Walker.Keys.NONE, Edge.out(at(1.1, 0), BLOCK, EAST));
	}

	@Test
	void brakesBeforeItSlidesOffTheEdge() {
		assertEquals(Walker.Keys.FORWARD, Edge.out(at(1.1, 0.1), BLOCK, EAST));
	}

	@Test
	void walksBackUntilTheWholeBodyIsOnTheBlock() {
		assertEquals(Walker.Keys.FORWARD, Edge.back(at(1.1, 0), BLOCK, EAST));
		assertEquals(Walker.Keys.FORWARD, Edge.back(at(0.75, 0), BLOCK, EAST));
		assertEquals(Walker.Keys.NONE, Edge.back(at(0.75, -0.05), BLOCK, EAST), "slides on far enough");
		assertEquals(Walker.Keys.NONE, Edge.back(at(0.65, 0), BLOCK, EAST));
	}

	@Test
	void isBackOnlyWhenTheWholeBodyIsOnTheBlock() {
		assertFalse(Edge.isBack(at(0.75, -0.05), BLOCK, EAST), "still slides there");
		assertTrue(Edge.isBack(at(0.65, 0), BLOCK, EAST));
	}

	/** On ordinary ground, where the player slides on for about twice its speed. */
	private static Motion at(double x, double vx) {
		return new Motion(x, 1, 0.5, vx, 0, true, false, Body.push(true, Body.MOVEMENT_SPEED, Body.FRICTION), Body.keep(true, Body.FRICTION));
	}
}
