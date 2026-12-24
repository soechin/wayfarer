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
}
