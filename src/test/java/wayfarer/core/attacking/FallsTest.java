package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Stride.At;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The player stands in the middle of the block at 0 0 with 20 health. To the south, from z = 2 on, there is no ground. */
class FallsTest {
	private static final Ground EDGE = new Ground((_, y, z) -> y == 0 && z < 2 ? Cell.SOLID : Cell.OPEN);

	@Test
	void aBlowFromTheOtherSideThrowsThemOverTheEdge() {
		assertEquals(20, falls(EDGE, new At(0.5, 0.5)).cost(1, 180), 1e-9);
		assertEquals(0, falls(EDGE, new At(0.5, 0.5)).cost(1, 0), "it throws them away from the edge");
	}

	@Test
	void itDependsOnWhereTheyAreThen() {
		Falls falls = falls(EDGE, new At(0.5, 0.5), new At(0.5, -0.5), new At(0.5, -2.5));
		assertEquals(20, falls.cost(1, 180), 1e-9);
		assertEquals(0, falls.cost(3, 180));
		assertEquals(0, falls.cost(9, 180), "they stay where the path ends");
	}

	@Test
	void waterAndFencesAreNoFall() {
		assertEquals(0, falls(new Ground((_, y, z) -> y == 0 && z < 2 ? Cell.SOLID : y == 0 ? Cell.AVOID : Cell.OPEN), new At(0.5, 0.5)).cost(1, 180), "a pond");
		assertEquals(0, falls(new Ground((_, y, z) -> y == 0 ? Cell.SOLID : z == 1 ? Cell.AVOID : Cell.OPEN), new At(0.5, 0.5)).cost(1, 180), "a fence");
		assertEquals(20, falls(new Ground((_, y, z) -> y == 0 && z < 2 ? Cell.SOLID : y == 0 ? Cell.HARMFUL : Cell.OPEN), new At(0.5, 0.5)).cost(1, 180), 1e-9, "lava");
	}

	/** On the way they go up a step, and stop at a wall, where the feet stay where they were. */
	@Test
	void followsTheFeet() {
		Ground step = new Ground((_, y, z) -> y == 0 || y == 1 && z < 0 || y < 9 && z < -1 ? Cell.SOLID : Cell.OPEN);
		assertEquals(0, falls(step, new At(0.5, -0.5), new At(0.5, -1.5)).cost(2, 0));
	}

	private static Falls falls(Ground ground, At... after) {
		return new Falls(ground, new Pos(0, 1, 0), new Path(new At(0.5, 0.5), List.of(after)), 20);
	}
}
