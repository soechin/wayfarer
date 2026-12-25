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
		assertEquals(Keys.BACK, Edge.out(at(0.5, 0), BLOCK, EAST));
		assertEquals(Keys.BACK, Edge.out(at(1.01, 0), BLOCK, EAST));
		assertEquals(Keys.NONE, Edge.out(at(1.01, 0.05), BLOCK, EAST), "slides on far enough");
		assertEquals(Keys.NONE, Edge.out(at(1.1, 0), BLOCK, EAST));
	}

	@Test
	void brakesBeforeItSlidesOffTheEdge() {
		assertEquals(Keys.FORWARD, Edge.out(at(1.1, 0.1), BLOCK, EAST));
	}

	@Test
	void walksBackUntilTheWholeBodyIsOnTheBlock() {
		assertEquals(Keys.FORWARD, Edge.back(at(1.1, 0), BLOCK, EAST));
		assertEquals(Keys.FORWARD, Edge.back(at(0.75, 0), BLOCK, EAST));
		assertEquals(Keys.NONE, Edge.back(at(0.75, -0.05), BLOCK, EAST), "slides on far enough");
		assertEquals(Keys.NONE, Edge.back(at(0.65, 0), BLOCK, EAST));
	}

	@Test
	void isBackOnlyWhenTheWholeBodyIsOnTheBlock() {
		assertFalse(Edge.isBack(at(0.75, -0.05), BLOCK, EAST), "still slides there");
		assertTrue(Edge.isBack(at(0.65, 0), BLOCK, EAST));
	}

	/** Tick by tick, from many places on the block, with the speed of a player who sneaks. */
	@Test
	void comesToRestAboutAsFarOutAsItSays() {
		double push = 0.3 * Body.push(true, Body.MOVEMENT_SPEED, Body.FRICTION);
		for (int start = 0; start < 100; start++) {
			Motion m = at(0.3 + 0.006 * start, 0);
			Keys keys = Edge.out(m, BLOCK, EAST);
			while (keys != Keys.NONE || m.vx() > 0) {
				double vx = m.vx() - keys.ahead() * push;
				m = at(m.x() + vx, vx < Body.MIN_SPEED ? 0 : vx * m.keep());
				keys = Edge.out(m, BLOCK, EAST);
			}
			assertEquals(Edge.OUT, m.depth(BLOCK, EAST), 0.035, "from " + (0.3 + 0.006 * start));
		}
	}

	/** On ordinary ground, where the player slides on for about twice its speed. */
	private static Motion at(double x, double vx) {
		return new Motion(x, 1, 0.5, vx, 0, 0, true, false, Body.push(true, Body.MOVEMENT_SPEED, Body.FRICTION), Body.keep(true, Body.FRICTION));
	}
}
