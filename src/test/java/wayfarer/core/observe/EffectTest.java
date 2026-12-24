package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

import java.util.List;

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

	@Test
	void eachHasALineByItsId() {
		assertEquals(List.of("poison left=5s", "speed left=90s"), Effect.lines(List.of(new Effect("speed", 0, 1800), new Effect("poison", 0, 100))));
		assertEquals(List.of(), Effect.lines(List.of()));
	}

	@Test
	void onlyAStrongerOneHasALevel() {
		assertEquals(List.of("speed level=2 left=90s"), Effect.lines(List.of(new Effect("speed", 1, 1800))));
	}
}
