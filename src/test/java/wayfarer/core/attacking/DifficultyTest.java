package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DifficultyTest {
	@Test
	void aHitDependsOnTheDifficulty() {
		assertEquals(0, Difficulty.PEACEFUL.scale(3));
		assertEquals(2.5, Difficulty.EASY.scale(3));
		assertEquals(3, Difficulty.NORMAL.scale(3));
		assertEquals(4.5, Difficulty.HARD.scale(3));
	}

	@Test
	void aSmallHitIsNotRaisedWhenItIsEasy() {
		assertEquals(1, Difficulty.EASY.scale(1));
	}

	/** By the vanilla formula with 10, 6 and 2. */
	@Test
	void arrowsFlyStraighterWhenItIsHarder() {
		assertEquals(0.172, Difficulty.EASY.spread(), 0.001);
		assertEquals(0.103, Difficulty.NORMAL.spread(), 0.001);
		assertEquals(0.034, Difficulty.HARD.spread(), 0.001);
	}
}
