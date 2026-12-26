package wayfarer.core.eating;

import org.junit.jupiter.api.Test;
import wayfarer.core.eating.EatRules.Food;
import wayfarer.core.eating.HealRules.Body;
import wayfarer.core.eating.HealRules.Remedy;
import wayfarer.core.observe.Effect;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** With 14 health to lose, as from the fire after lava. */
class HealRulesTest {
	private static final double FIRE = 14;
	private static final Remedy BREAD = food("bread", 5, 6);
	private static final Remedy BEEF = food("cooked_beef", 8, 12.8);
	private static final Remedy SPIDER_EYE = new Remedy(new Food("spider_eye", "spider_eye", false, List.of("poison"), false, false), 2, 3.2, List.of());
	/** 4 health of each effect. */
	private static final List<Effect> GOLDEN = List.of(new Effect("regeneration", 1, 100), new Effect("absorption", 0, 2400));
	private static final Remedy GOLDEN_APPLE = new Remedy(anyTime("golden_apple"), 4, 9.6, GOLDEN);
	private static final Remedy HEALING = potion("healing", new Effect("instant_health", 0, 1));
	private static final Remedy AGAINST_FIRE = potion("fire_resistance", new Effect("fire_resistance", 0, 3600));
	private static final Remedy SWIFTNESS = potion("swiftness", new Effect("speed", 0, 3600));

	@Test
	void whoeverWillLiveEatsWhatFillsMost() {
		assertEquals(BEEF.food(), choose(body(20, 14, 0), BREAD, BEEF, GOLDEN_APPLE));
	}

	@Test
	void whoeverWillLiveKeepsWhatIsGoodForMore() {
		assertNull(choose(body(20, 14, 0), GOLDEN_APPLE, HEALING));
		assertNull(choose(body(16, 20, 0), GOLDEN_APPLE), "just enough health");
		assertNull(choose(body(12, 20, 6), GOLDEN_APPLE, BEEF), "4 more come back by themselves");
	}

	@Test
	void whoeverWouldDieHasWhatIsJustEnough() {
		assertEquals(GOLDEN_APPLE.food(), choose(body(12, 20, 0), AGAINST_FIRE, GOLDEN_APPLE));
		assertEquals(HEALING.food(), choose(body(12, 20, 0), GOLDEN_APPLE, HEALING, AGAINST_FIRE));
		assertEquals(AGAINST_FIRE.food(), choose(body(1, 20, 0), GOLDEN_APPLE, AGAINST_FIRE, HEALING));
	}

	/** They need 11, and 4 come back by themselves, so that the 4 of the potion are too few. */
	@Test
	void whatComesBackByItselfIsNotWhatARemedyGives() {
		assertEquals(GOLDEN_APPLE.food(), choose(body(5, 20, 6), HEALING, GOLDEN_APPLE));
	}

	@Test
	void somethingOrdinaryGoesFirstIfItIsEnough() {
		assertEquals(BEEF.food(), choose(body(12, 14, 0), GOLDEN_APPLE, BEEF, HEALING));
	}

	@Test
	void ifNothingIsEnoughWhatGivesMostGoesFirst() {
		assertEquals(GOLDEN_APPLE.food(), choose(body(3, 10, 0), HEALING, BEEF, GOLDEN_APPLE), "beef does not make them full");
		assertEquals(BEEF.food(), choose(body(3, 14, 0), HEALING, BEEF));
	}

	@Test
	void foodThatDoesNotMakeThemFullIsBetterThanNothing() {
		assertEquals(BEEF.food(), choose(body(3, 4, 0), BREAD, BEEF));
	}

	@Test
	void anEffectThatTheyHaveDoesNotCountTwice() {
		assertNull(choose(new Body(3, 14, 0, GOLDEN), GOLDEN_APPLE));
		assertEquals(GOLDEN_APPLE.food(), choose(new Body(3, 14, 0, List.of(new Effect("regeneration", 0, 100))), GOLDEN_APPLE), "a weaker one does not count");
		assertEquals(AGAINST_FIRE.food(), choose(new Body(3, 20, 0, List.of(new Effect("speed", 1, 1800))), AGAINST_FIRE), "another one does not count");
	}

	@Test
	void whatDoesNotHelpStaysInTheInventory() {
		assertNull(choose(body(3, 20, 0), SWIFTNESS, BEEF), "not hungry");
		assertNull(choose(body(3, 14, 0), SPIDER_EYE), "poison");
		assertNull(choose(body(3, 14, 0)));
	}

	@Test
	void inLavaTheyDrinkWhatKeepsItFromHurting() {
		Effect fireproof = AGAINST_FIRE.effects().getFirst();
		Remedy enchanted = new Remedy(anyTime("enchanted_golden_apple"), 4, 9.6, List.of(GOLDEN.getFirst(), fireproof));
		assertEquals(AGAINST_FIRE.food(), againstFire(List.of(), GOLDEN_APPLE, enchanted, HEALING, AGAINST_FIRE), "what does nothing else goes first");
		assertEquals(enchanted.food(), againstFire(GOLDEN, enchanted));
		assertNull(againstFire(List.of(fireproof), AGAINST_FIRE), "they have it already");
		assertNull(againstFire(List.of(), GOLDEN_APPLE, BEEF));
	}

	@Test
	void whatIsHarmfulOrCannotBeEatenIsNotForLavaEither() {
		Remedy bad = new Remedy(new Food("stew", "stew", true, List.of("poison"), false, false), 0, 0, AGAINST_FIRE.effects());
		Remedy meal = new Remedy(new Food("meal", "meal", false, List.of(), false, false), 0, 0, AGAINST_FIRE.effects());
		assertNull(againstFire(List.of(), bad, meal));
	}

	private static Food againstFire(List<Effect> on, Remedy... carried) {
		return HealRules.againstFire(List.of(carried), on);
	}

	private static Food choose(Body body, Remedy... carried) {
		return HealRules.choose(List.of(carried), body, FIRE);
	}

	private static Body body(double health, int food, double saturation) {
		return new Body(health, food, saturation, List.of());
	}

	private static Remedy food(String id, int nutrition, double saturation) {
		return new Remedy(new Food(id, id, false, List.of(), false, false), nutrition, saturation, List.of());
	}

	private static Remedy potion(String which, Effect effect) {
		return new Remedy(anyTime("potion[" + which + "]"), 0, 0, List.of(effect));
	}

	private static Food anyTime(String name) {
		return new Food(name.replaceFirst("\\[.*", ""), name, true, List.of(), false, false);
	}
}
