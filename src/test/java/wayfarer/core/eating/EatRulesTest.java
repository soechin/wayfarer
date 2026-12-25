package wayfarer.core.eating;

import org.junit.jupiter.api.Test;
import wayfarer.core.eating.EatRules.Choice;
import wayfarer.core.eating.EatRules.Food;
import wayfarer.core.observe.Effect;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EatRulesTest {
	private static final Food BREAD = new Food("bread", "bread", false, List.of(), false, false);
	private static final Food APPLE = new Food("apple", "apple", false, List.of(), false, false);
	private static final Food GOLDEN_APPLE = new Food("golden_apple", "golden_apple", true, List.of(), false, false);
	private static final Food SPIDER_EYE = new Food("spider_eye", "spider_eye", false, List.of("poison"), false, false);
	private static final Food HEALING = potion("healing");
	private static final Food SWIFTNESS = potion("swiftness");
	private static final Food POISON = potion("poison", "poison");

	@Test
	void aHungryPlayerEatsWhatIsAskedFor() {
		assertEquals(new Choice(null, BREAD), EatRules.choose("bread", true, List.of(APPLE, BREAD, BREAD), true));
	}

	@Test
	void aPlayerWhoIsNotHungryCannotEat() {
		assertEquals("ERR NOT_ALLOWED | you are not hungry, and can eat bread only when you are | hint=go on, and eat when food in get_status is lower",
			answer("bread", List.of(BREAD), false));
	}

	@Test
	void someThingsCanBeHadAnyTime() {
		assertEquals(new Choice(null, GOLDEN_APPLE), EatRules.choose("golden_apple", true, List.of(GOLDEN_APPLE), false));
	}

	@Test
	void whatIsNotCarriedCannotBeEaten() {
		assertEquals("ERR NO_ITEM | you carry no bread; you carry to eat or drink: apple, potion[healing] | hint=eat something you carry, or get it first",
			answer("bread", List.of(APPLE, HEALING, APPLE), true));
	}

	@Test
	void whatIsHarmfulIsNotOffered() {
		assertEquals("ERR NO_ITEM | you carry no bread; you carry nothing good to eat or drink | hint=get something to eat or drink first",
			answer("bread", List.of(SPIDER_EYE), true));
	}

	@Test
	void whatIsNoFoodCannotBeEaten() {
		assertEquals("ERR INVALID_ARGUMENT | stick is nothing to eat or drink from the hand; you carry to eat or drink: bread"
			+ " | hint=name something to eat or drink", EatRules.choose("stick", false, List.of(BREAD), true).answer().text());
		assertEquals("ERR INVALID_ARGUMENT | stick is nothing to eat or drink from the hand; you carry nothing good to eat or drink"
			+ " | hint=get something to eat or drink first", EatRules.choose("stick", false, List.of(), true).answer().text());
	}

	@Test
	void whatCanDoHarmIsRefused() {
		assertEquals("ERR NOT_ALLOWED | spider_eye can give you poison | hint=eat or drink something else", answer("spider_eye", List.of(SPIDER_EYE), true));
	}

	@Test
	void hungerIsWorthIt() {
		Food flesh = new Food("rotten_flesh", "rotten_flesh", false, List.of("hunger"), false, false);
		assertEquals(new Choice(null, flesh), EatRules.choose("rotten_flesh", true, List.of(flesh), true));
	}

	@Test
	void hungerIsNotNamedAsTheHarm() {
		Food pufferfish = new Food("pufferfish", "pufferfish", false, List.of("poison", "hunger", "nausea"), false, false);
		assertEquals("ERR NOT_ALLOWED | pufferfish can give you poison, nausea | hint=eat or drink something else",
			answer("pufferfish", List.of(pufferfish), true));
	}

	@Test
	void whatTeleportsIsRefused() {
		Food chorus = new Food("chorus_fruit", "chorus_fruit", true, List.of(), true, false);
		assertEquals("ERR NOT_ALLOWED | chorus_fruit teleports you to a random place nearby, which can be a dangerous one"
			+ " | hint=eat or drink something else", answer("chorus_fruit", List.of(chorus), true));
	}

	@Test
	void whatHidesItsEffectIsRefused() {
		Food stew = new Food("suspicious_stew", "suspicious_stew", true, List.of(), false, true);
		assertEquals("ERR NOT_ALLOWED | suspicious_stew does not show which effect it has, and that can be poison"
			+ " | hint=eat or drink something else", answer("suspicious_stew", List.of(stew), true));
	}

	@Test
	void ofSeveralKindsOneMustBeNamed() {
		assertEquals("ERR INVALID_ARGUMENT | you carry several kinds of potion: potion[healing], potion[swiftness] | hint=give one of these as item",
			answer("potion", List.of(HEALING, SWIFTNESS, POISON), true));
	}

	@Test
	void oneOfSeveralKindsCanBeNamed() {
		assertEquals(new Choice(null, SWIFTNESS), EatRules.choose("potion[swiftness]", true, List.of(HEALING, SWIFTNESS), true));
	}

	@Test
	void theOnlyKindThatIsNotHarmfulNeedNotBeNamed() {
		assertEquals(new Choice(null, HEALING), EatRules.choose("potion", true, List.of(POISON, HEALING), true));
	}

	@Test
	void tellsTheEffectsThatCame() {
		assertEquals("absorption:120s,regeneration:5s", EatRules.gained(List.of(new Effect("speed", 0, 500)),
			List.of(new Effect("speed", 0, 466), new Effect("regeneration", 1, 98), new Effect("absorption", 0, 2398))));
		assertEquals("speed:90s", EatRules.gained(List.of(new Effect("fire_resistance", 0, 3600)),
			List.of(new Effect("fire_resistance", 0, 3560), new Effect("speed", 0, 1800))), "shorter than another one");
	}

	@Test
	void anEffectCountsAgainWhenItIsLongerOrStronger() {
		List<Effect> before = List.of(new Effect("speed", 0, 500), new Effect("hunger", 0, 100));
		assertEquals("hunger:30s,speed:10s", EatRules.gained(before, List.of(new Effect("speed", 1, 200), new Effect("hunger", 0, 600))));
	}

	@Test
	void tellsNothingWhenNoEffectCame() {
		assertNull(EatRules.gained(List.of(new Effect("speed", 0, 500)), List.of()));
	}

	private static Food potion(String kind, String... harm) {
		return new Food("potion", "potion[" + kind + "]", true, List.of(harm), false, false);
	}

	private static String answer(String wanted, List<Food> carried, boolean hungry) {
		return EatRules.choose(wanted, true, carried, hungry).answer().text();
	}
}
