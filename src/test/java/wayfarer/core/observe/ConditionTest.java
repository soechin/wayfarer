package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.Kv;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConditionTest {
	private static final int FULL = 300;

	private static String told(int air, int level, int points) {
		return new Condition(air, FULL, level, points, 31).addTo(Kv.of("OK")).toString();
	}

	@Test
	void fullAirAndNoExperienceAreNotTold() {
		assertEquals("OK", told(FULL, 0, 0));
	}

	@Test
	void airIsToldInSecondsThatAreCertain() {
		assertEquals("OK air=14s", told(FULL - 1, 0, 0));
		assertEquals("OK air=1s", told(20, 0, 0));
		assertEquals("OK air=0s", told(19, 0, 0));
	}

	@Test
	void belowNothingThereIsNoAirLeft() {
		assertEquals("OK air=0s", told(-20, 0, 0));
	}

	@Test
	void experienceIsToldWithWhatTheNextLevelNeeds() {
		assertEquals("OK level=12 xp=14/31", told(FULL, 12, 14));
	}

	@Test
	void eitherALevelOrAPointIsExperience() {
		assertEquals("OK level=12 xp=0/31", told(FULL, 12, 0));
		assertEquals("OK level=0 xp=3/31", told(FULL, 0, 3));
	}
}
