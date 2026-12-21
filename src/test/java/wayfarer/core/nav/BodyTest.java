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
	void fallsOfThreeBlocksAreSafe() {
		assertEquals(3, Body.MAX_DROP);
	}
}
