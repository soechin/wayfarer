package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BodyTest {
	@Test
	void aJumpRisesJustOverOneBlock() {
		assertEquals(1.2522, Body.JUMP_HEIGHT, 1e-4);
		assertEquals(1, Body.CLIMB);
	}

	@Test
	void roomForTheBodyAndForAJump() {
		assertEquals(2, Body.ROOM);
		assertEquals(3, Body.JUMP_ROOM);
	}

	@Test
	void movesTakeTheTimeVanillaPhysicsGives() {
		assertEquals(4.633, Body.walkTicks(), 1e-3);
		assertEquals(9, Body.climbTicks());
		assertEquals(0, Body.fallTicks(0));
		assertEquals(5, Body.fallTicks(1));
		assertEquals(7, Body.fallTicks(2));
		assertEquals(9, Body.fallTicks(3));
	}

	@Test
	void keysPushLessOnIceAndLeastInTheAir() {
		assertEquals(0.098, Body.push(true, Body.MOVEMENT_SPEED, 0.6), 1e-9, "ordinary ground");
		assertEquals(0.0225, Body.push(true, Body.MOVEMENT_SPEED, 0.98), 1e-4, "ice: 0.098 * 0.216 / 0.98^3");
		assertEquals(0.0196, Body.push(false, Body.MOVEMENT_SPEED, 0.98), 1e-9, "air");
		assertEquals(0.546, Body.keep(true, 0.6), 1e-9);
		assertEquals(0.8918, Body.keep(true, 0.98), 1e-9);
		assertEquals(0.91, Body.keep(false, 0.6), 1e-9);
	}

	@Test
	void fallsOfThreeBlocksAreSafe() {
		assertEquals(3, Body.MAX_DROP);
	}
}
