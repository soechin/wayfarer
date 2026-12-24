package wayfarer.core.brewing;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BrewsTest {
	@Test
	void anIngredientChangesThePotionAndNotTheBottle() {
		for (String bottle : List.of("potion", "splash_potion", "lingering_potion")) {
			assertEquals(bottle + "[awkward]", Brews.after(bottle + "[water]", "nether_wart"));
			assertEquals(bottle + "[fire_resistance]", Brews.after(bottle + "[awkward]", "magma_cream"));
		}
	}

	@Test
	void gunpowderAndDragonBreathChangeTheBottleAndNotThePotion() {
		assertEquals("splash_potion[strong_healing]", Brews.after("potion[strong_healing]", "gunpowder"));
		assertEquals("lingering_potion[water]", Brews.after("splash_potion[water]", "dragon_breath"));
	}

	@Test
	void whatAnIngredientDoesNotChangeStaysAsItIs() {
		assertEquals("potion[awkward]", Brews.after("potion[awkward]", "nether_wart"));
		assertEquals("splash_potion[healing]", Brews.after("splash_potion[healing]", "gunpowder"));
		assertEquals("potion[healing]", Brews.after("potion[healing]", "dragon_breath"));
		assertEquals("potion[water]", Brews.after("potion[water]", "dirt"));
	}

	@Test
	void eachBottleBecomesOnlyOneThingWithAnIngredient() {
		Stream<String> bottles = Brews.ALL.stream().map(brew -> brew.ingredient() + brew.from());
		assertEquals(Brews.ALL.size(), bottles.distinct().count());
	}

	@Test
	void aBottleIsMeantByItsNameOrWithoutThePotion() {
		assertTrue(Brews.means("potion[water]", "potion[water]"));
		assertTrue(Brews.means("potion", "potion[water]"));
		assertFalse(Brews.means("potion[awkward]", "potion[water]"));
		assertFalse(Brews.means("splash_potion", "potion[water]"));
	}
}
