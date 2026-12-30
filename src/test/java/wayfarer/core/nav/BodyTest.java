package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BodyTest {
	@Test
	void aJumpRisesJustOverOneBlock() {
		assertEquals(1.2522, Body.JUMP_HEIGHT, 1e-4);
		assertEquals(1, Body.CLIMB);
	}

	@Test
	void aJumpBoostRaisesTheJump() {
		assertEquals(1.836, Body.jumpHeight(0.1), 1e-3, "Jump Boost I");
		assertEquals(2.517, Body.jumpHeight(0.2), 1e-3, "Jump Boost II");
		assertEquals(1.153, Body.rise(0.4), 1e-3, "after a blow");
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
	void isLevelWhereAFallTakesOneTickAtMost() {
		assertTrue(Body.isLevel(-1), "higher");
		assertTrue(Body.isLevel(0));
		assertTrue(Body.isLevel(0.0625), "a dirt path");
		assertFalse(Body.isLevel(0.125), "soul sand");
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
}
