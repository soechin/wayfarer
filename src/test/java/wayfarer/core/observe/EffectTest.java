package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EffectTest {
	private static String lasts(int ticks) {
		return new Effect("speed", 0, ticks).lasts();
	}

	@Test
	void whatIsLeftIsToldInWholeSeconds() {
		assertEquals("90s", lasts(1800));
		assertEquals("90s", lasts(1791));
		assertEquals("89s", lasts(1789));
	}

	@Test
	void whatDoesNotEndLastsForever() {
		assertEquals("forever", lasts(Effect.ENDLESS));
	}
}
