package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlopeTest {
	/** From 60 blocks high down to 40, over 100 blocks. */
	private final Slope slope = new Slope(new Pos(0, 60, 0), new Pos(100, 40, 0));

	@Test
	void nearTheSlopeAStepCostsNoMore() {
		assertEquals(0, slope.ticks(new Pos(50, 54, 0)));
		assertEquals(0, slope.ticks(new Pos(50, 46, 0)));
	}

	@Test
	void eachBlockFartherOffCostsMore() {
		double one = slope.ticks(new Pos(50, 55, 0));
		assertTrue(one > 0);
		assertEquals(3 * one, slope.ticks(new Pos(50, 57, 0)));
		assertEquals(3 * one, slope.ticks(new Pos(50, 43, 0)), "below it");
	}

	@Test
	void theSlopeEndsWhereThePlayerSetOutAndAtTheTarget() {
		assertEquals(0, slope.ticks(new Pos(-50, 60, 0)));
		assertEquals(0, slope.ticks(new Pos(100, 40, 0)));
	}

	@Test
	void aSteepWayMayWindAtAnyHeight() {
		Pos from = new Pos(0, 60, 0);
		Pos high = new Pos(20, 90, 0);
		assertTrue(new Slope(from, new Pos(40, 40, 0)).ticks(high) > 0, "2 blocks to a side for each block down");
		assertEquals(0, new Slope(from, new Pos(39, 40, 0)).ticks(high));
	}

	@Test
	void thereIsNoneForAPlayerWhoSetOutAtTheTarget() {
		Pos target = new Pos(0, 60, 0);
		assertEquals(0, new Slope(target, target).ticks(target.offset(3, 9, 0)));
	}
}
