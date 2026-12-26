package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** That of a blaze, just shot. */
class FireballTest {
	private static final Fireball SHOT = new Fireball(0.1, 0.1);

	@Test
	void getsFasterWithEveryTick() {
		assertEquals(0.19, SHOT.next().speed(), 1e-9);
		assertEquals((0.19 + 0.1) * 0.95, SHOT.next().next().speed(), 1e-9);
	}

	@Test
	void isAsFastAsWhatGetsThereAtTheSameTime() {
		assertEquals(0.19, SHOT.steady(0.1), 1e-9, "there in the first tick");
		// Measured in the game: 8.06 blocks in 13 ticks.
		assertEquals(8.06 / 13, SHOT.steady(8), 1e-3);
	}

	@Test
	void oneThatIsNotPushedNeverGetsFar() {
		assertEquals(0, new Fireball(0, 0).steady(8));
	}
}
