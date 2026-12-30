package wayfarer.core.using;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HoneyRulesTest {
	private static final String HIVE = "beehive at 1,2,3";

	@Test
	void aFullHiveInSmokeGivesHoney() {
		assertNull(HoneyRules.refusal("glass_bottle", HIVE, HoneyRules.FULL, true));
	}

	@Test
	void anotherBlockGivesNone() {
		assertEquals("ERR NOT_ALLOWED | shears does nothing to stone at 1,2,3 | hint=name the position of a beehive or bee_nest",
			HoneyRules.refusal("shears", "stone at 1,2,3", null, true).text());
	}

	@Test
	void oneThatIsNotFullGivesNone() {
		assertEquals("ERR NOT_ALLOWED | beehive at 1,2,3 has honey_level=4, and gives something only at 5"
			+ " | hint=use another one, or call it again when its bees have filled it", HoneyRules.refusal("shears", HIVE, HoneyRules.FULL - 1, true).text());
	}

	@Test
	void theBeesWouldAttackWithoutSmoke() {
		assertEquals("ERR NOT_ALLOWED | no campfire burns below beehive at 1,2,3, so its bees would attack you"
			+ " | hint=place a campfire below it, at most 5 blocks down with only air between them, or light the one that is there with flint_and_steel; then"
			+ " call it again",
			HoneyRules.refusal("glass_bottle", HIVE, HoneyRules.FULL, false).text());
	}
}
