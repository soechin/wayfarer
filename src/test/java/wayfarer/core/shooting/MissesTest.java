package wayfarer.core.shooting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MissesTest {
	private final Misses<String> misses = new Misses<>();

	@Test
	void severalArrowsInARowWithoutAnEffectAreEnough() {
		shoot(Misses.MOST - 1);
		assertFalse(misses.isInVain("ghast"));
		shoot(1);
		assertTrue(misses.isInVain("ghast"));
		assertFalse(misses.isInVain("blaze"), "each is counted for itself");
	}

	@Test
	void oneThatHurtsItStartsThatAnew() {
		shoot(Misses.MOST);
		misses.hurt("ghast");
		assertFalse(misses.isInVain("ghast"));
		shoot(Misses.MOST - 1);
		assertFalse(misses.isInVain("ghast"));
	}

	private void shoot(int arrows) {
		for (int i = 0; i < arrows; i++) misses.shot("ghast");
	}
}
