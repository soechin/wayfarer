package wayfarer.core.crafting;

import org.junit.jupiter.api.Test;
import wayfarer.core.crafting.Recipe.Need;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeTest {
	private static final int IN_HAND = 1;
	private static final int AT_TABLE = 2;

	private static Recipe recipe(boolean table, int makes, int enough, Need... needs) {
		return new Recipe(table ? AT_TABLE : IN_HAND, table, makes, 0, 0, enough, List.of(needs));
	}

	/** One that uses up one of the item itself, such as to dye a bundle or to copy a smithing template. */
	private static Recipe ofItself(int makes, int has) {
		return new Recipe(IN_HAND, false, makes, 1, has, 2, List.of());
	}

	@Test
	void aCraftThatMakesSeveralIsDoneAsOftenAsItTakes() {
		assertEquals(2, recipe(false, 4, 0).crafts(5));
	}

	@Test
	void aRecipeWithoutACraftingTableComesFirst() {
		assertEquals(IN_HAND, Recipe.choose(List.of(recipe(true, 1, 1), recipe(false, 1, 1)), 1).id());
	}

	@Test
	void aRecipeWithTooLittleForAllCraftsIsNotTaken() {
		assertEquals(AT_TABLE, Recipe.choose(List.of(recipe(false, 1, 1), recipe(true, 1, 2)), 2).id());
	}

	@Test
	void thereIsNoRecipeToTakeWithoutEnough() {
		assertNull(Recipe.choose(List.of(recipe(false, 1, 0)), 1));
	}

	@Test
	void whatIsMissingIsCountedForAllCrafts() {
		assertEquals("fence needs planks n=8 (you carry 5), stick n=4 (you carry 0)",
			Recipe.missing("fence", List.of(recipe(true, 3, 1, new Need("planks", 4, 5), new Need("stick", 2, 0))), 6));
	}

	@Test
	void whatIsDyedAlreadyMakesNothing() {
		assertTrue(ofItself(1, 1).canMakeNothing(1));
		assertFalse(ofItself(1, 0).canMakeNothing(1));
	}

	@Test
	void whatTheFirstCraftHasDyedMakesNothingInTheNext() {
		assertTrue(ofItself(1, 0).canMakeNothing(2));
	}

	@Test
	void anotherRecipeAlwaysMakesSomething() {
		assertFalse(recipe(false, 1, 2).canMakeNothing(2));
		assertFalse(ofItself(2, 1).canMakeNothing(4));
	}

	@Test
	void everyRecipeIsNamedWhenNoneHasEnough() {
		assertEquals("stick needs planks n=2 (you carry 1); or bamboo n=2 (you carry 0)",
			Recipe.missing("stick", List.of(recipe(false, 4, 0, new Need("planks", 2, 1)), recipe(false, 1, 0, new Need("bamboo", 2, 0))), 1));
	}

	@Test
	void anIngredientOfAFewItemsNamesThemAll() {
		assertEquals("red or blue or green", Need.name("dyes", List.of("red", "blue", "green")));
	}

	@Test
	void anIngredientOfManyItemsIsNamedByItsTag() {
		assertEquals("#planks (such as oak)", Need.name("planks", List.of("oak", "birch", "spruce", "cherry")));
	}

	@Test
	void anIngredientOfManyItemsWithoutATagNamesOne() {
		assertEquals("red or one of 3 others", Need.name(null, List.of("red", "blue", "green", "white")));
	}
}
