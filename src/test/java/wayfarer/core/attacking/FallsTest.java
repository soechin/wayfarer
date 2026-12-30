package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightOdds.Hurl;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Ground.Landing;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Stride.At;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static wayfarer.core.attacking.Falls.cost;

/** The player stands in the middle of the block at 0 0 with 20 health. To the south, from z = 2 on, there is no ground. */
class FallsTest {
	private static final Ground EDGE = new Ground((_, y, z) -> y == 0 && z < 2 ? Cell.SOLID : Cell.OPEN);

	@Test
	void aBlowFromTheOtherSideThrowsThemOverTheEdge() {
		assertEquals(20, cost(falls(EDGE, new At(0.5, 0.5)).thrown(1, 180)), 1e-9);
		assertEquals(0, cost(falls(EDGE, new At(0.5, 0.5)).thrown(1, 0)), "it throws them away from the edge");
	}

	@Test
	void itDependsOnWhereTheyAreThen() {
		Falls falls = falls(EDGE, new At(0.5, 0.5), new At(0.5, -0.5), new At(0.5, -2.5));
		assertEquals(20, cost(falls.thrown(1, 180)), 1e-9);
		assertEquals(0, cost(falls.thrown(3, 180)));
		assertEquals(0, cost(falls.thrown(9, 180)), "they stay where the path ends");
	}

	/** 5 of the 16 ways lead over the edge far enough. */
	@Test
	void inAnyDirectionItIsAsLikelyAsThereAreWaysToIt() {
		Falls falls = falls(EDGE, new At(0.5, 0.5));
		List<Landing> anywhere = falls.behindShield(Hurl.ANYWHERE, 1, 0);
		assertEquals(List.of(20.0), anywhere.stream().map(Landing::damage).toList());
		assertEquals(anywhere, falls.behindShield(Hurl.ANYWHERE, 1, 180), "whatever way it strikes from, and also when it is asked again");
		double likely = anywhere.getFirst().likely();
		assertEquals(5 / 16.0, likely, 1e-9);
		assertEquals(20, cost(falls.thrown(Hurl.ANYWHERE, 1, 180)), 1e-9, "without a shield, the blow itself throws them, too");
		assertEquals(20 * likely, cost(falls.thrown(Hurl.ANYWHERE, 1, 0)), 1e-9);
	}

	/** Vanilla: the first 3 blocks from the highest point are free, and a blow throws them up by 1.15 blocks, but one of a hoglin by 2.74 on average. */
	@Test
	void costsAsMuchAsItIsDeep() {
		assertEquals(0, cost(falls(deep(2), new At(0.5, 0.5)).thrown(1, 180)));
		assertEquals(1, cost(falls(deep(3), new At(0.5, 0.5)).thrown(1, 180)), 1e-9);
		assertEquals(3, cost(falls(deep(5), new At(0.5, 0.5)).thrown(1, 180)), 1e-9);
		assertEquals(4, cost(falls(deep(5), new At(0.5, 0.5)).thrown(Hurl.ANYWHERE, 1, 180)), 1e-9);
		assertEquals(18, cost(falls(deep(20), new At(0.5, 0.5)).thrown(1, 180)), 1e-9);
		assertEquals(20, cost(falls(deep(22), new At(0.5, 0.5)).thrown(1, 180)), 1e-9, "all that they have, but no more");
	}

	/** A ledge 1 block wide, 5 blocks deeper, and nothing behind it. */
	@Test
	void reckonsWithTheWorstOnTheWay() {
		Ground ledge = new Ground((_, y, z) -> y == 0 && z < 2 || y == -5 && z == 2 ? Cell.SOLID : Cell.OPEN);
		assertEquals(20, cost(falls(ledge, new At(0.5, 0.5)).thrown(1, 180)), 1e-9);
	}

	/** The edge is 4.5 blocks away. */
	@Test
	void aRavagerThrowsThemFarther() {
		Falls falls = falls(EDGE, new At(0.5, -2.5));
		assertEquals(0, cost(falls.thrown(Hurl.AS_USUAL, 1, 180)));
		assertEquals(20, cost(falls.thrown(Hurl.FAR, 1, 180)), 1e-9);
		assertEquals(0, cost(falls.thrown(Hurl.FAR, 1, 0)), "it throws them away from the edge");
	}

	/** In the first tick, the edge is 5.5 blocks away, and in the next one 9.5. */
	@Test
	void behindAShieldItDependsOnTheMobToo() {
		Falls falls = falls(EDGE, new At(0.5, -3.5), new At(0.5, -7.5));
		assertEquals(20, cost(falls.behindShield(Hurl.FAR, 1, 180)), 1e-9);
		assertEquals(0, cost(falls.behindShield(Hurl.FAR, 1, 0)), "it throws them away from the edge");
		assertEquals(0, cost(falls.behindShield(Hurl.FAR, 2, 180)), "it does not throw them that far");
		assertEquals(0, cost(falls.behindShield(Hurl.ANYWHERE, 1, 180)), "a hoglin does not throw them that far");
		Falls near = falls(EDGE, new At(0.5, 0.5));
		assertTrue(cost(near.behindShield(Hurl.ANYWHERE, 1, 0)) > 0);
		assertEquals(0, cost(near.behindShield(Hurl.AS_USUAL, 1, 180)));
	}

	@Test
	void waterAndFencesAreNoFall() {
		assertEquals(0, cost(falls(new Ground((_, y, z) -> y == 0 && z < 2 ? Cell.SOLID : y == 0 ? Cell.WATER : Cell.OPEN), new At(0.5, 0.5)).thrown(1, 180)), "a pond");
		assertEquals(0, cost(falls(new Ground((_, y, z) -> y == 0 ? Cell.SOLID : z == 1 ? Cell.AVOID : Cell.OPEN), new At(0.5, 0.5)).thrown(1, 180)), "a fence");
		assertEquals(20, cost(falls(new Ground((_, y, z) -> y == 0 && z < 2 ? Cell.SOLID : y == 0 ? Cell.HARMFUL : Cell.OPEN), new At(0.5, 0.5)).thrown(1, 180)), 1e-9, "lava");
	}

	/** On the way they go up a step, and stop at a wall, where the feet stay where they were. */
	@Test
	void followsTheFeet() {
		Ground step = new Ground((_, y, z) -> y == 0 || y == 1 && z < 0 || y < 9 && z < -1 ? Cell.SOLID : Cell.OPEN);
		assertEquals(0, cost(falls(step, new At(0.5, -0.5), new At(0.5, -1.5)).thrown(2, 0)));
	}

	/** From z = 2 on, the ground is so many blocks deeper. */
	private static Ground deep(int blocks) {
		return new Ground((_, y, z) -> y == (z < 2 ? 0 : -blocks) ? Cell.SOLID : Cell.OPEN);
	}

	private static Falls falls(Ground ground, At... after) {
		return new Falls(ground, new Pos(0, 1, 0), new Path(new At(0.5, 0.5), List.of(after)), 20);
	}
}
