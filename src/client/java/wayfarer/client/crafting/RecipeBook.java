package wayfarer.client.crafting;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import wayfarer.core.crafting.Recipe;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Reads the recipes that the player has unlocked from their recipe book. Client thread only. */
final class RecipeBook {
	/** Vanilla: the grid of a crafting table is this wide and high ({@code CraftingMenu.CRAFTING_GRID_WIDTH}, which is private). */
	private static final int TABLE_SIZE = 3;

	private RecipeBook() {
	}

	/** The recipes for {@code item}, each with what the player carries for it. */
	static List<Recipe> recipes(LocalPlayer player, Item item) {
		List<ItemStack> materials = player.getInventory().getNonEquipmentItems().stream().filter(Inventory::isUsableForCrafting).toList();
		ContextMap context = SlotDisplayContext.fromLevel(player.level());
		return player.getRecipeBook().getCollections().stream().flatMap(collection -> collection.getRecipes().stream())
			.filter(entry -> fits(entry.display(), TABLE_SIZE, TABLE_SIZE) && entry.craftingRequirements().isPresent() && makesWhatItShows(entry))
			.filter(entry -> entry.display().result().resolveForFirstStack(context).is(item))
			.map(entry -> recipe(entry, !fits(entry.display(), player.inventoryMenu.getGridWidth(), player.inventoryMenu.getGridHeight()),
				item, materials, context)).toList();
	}

	/** Whether the recipe book shows how to make the item in a furnace. */
	static boolean smelts(LocalPlayer player, Item item) {
		ContextMap context = SlotDisplayContext.fromLevel(player.level());
		return player.getRecipeBook().getCollections().stream().flatMap(collection -> collection.getRecipes().stream()).map(RecipeDisplayEntry::display)
			.anyMatch(display -> display instanceof FurnaceRecipeDisplay && display.result().resolveForFirstStack(context).is(item));
	}

	private static Recipe recipe(RecipeDisplayEntry entry, boolean table, Item item, List<ItemStack> carried, ContextMap context) {
		List<Ingredient> ingredients = entry.craftingRequirements().orElseThrow();
		int makes = entry.display().result().resolveForFirstStack(context).getCount();
		ItemStack one = new ItemStack(item);
		int uses = (int) ingredients.stream().filter(ingredient -> ingredient.test(one)).count();
		boolean copies = Recipe.copies(makes, uses);
		// Vanilla does not craft one item into the same, such as a red bundle dyed red (TransmuteRecipe.matches).
		List<ItemStack> materials = carried.stream().filter(stack -> makes > 1 || !stack.is(item)).toList();
		// As the server counts it, which does not use one item for two ingredients.
		StackedContents<Holder<Item>> contents = new StackedContents<>();
		materials.forEach(stack -> contents.account(stack.typeHolder(), stack.getCount()));
		int enough = contents.tryPickAll(ingredients, Integer.MAX_VALUE, null);
		if (copies && enough > 0) {
			// Each craft makes what the next one needs of the item, so only the rest can run out. A stack more is enough for all that one call makes.
			contents.account(one.typeHolder(), Item.DEFAULT_MAX_STACK_SIZE);
			enough = contents.tryPickAll(ingredients, Integer.MAX_VALUE, null);
		}
		int has = carried.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
		return new Recipe(entry.id().index(), table, makes, uses, has, enough,
			needs(ingredients, materials, context, ingredient -> copies && ingredient.test(one)));
	}

	/**
	 * Whether crafting it makes the item that the recipe book shows, and as many. Not so with dye on leather armor, which the player has
	 * already. Copying a map is shown once for every number of copies, but the server always lays out the most
	 * ({@code TransmuteRecipe.display} and {@code createPlacementInfo}), so only that one is right.
	 */
	private static boolean makesWhatItShows(RecipeDisplayEntry entry) {
		return !(entry.display().result() instanceof SlotDisplay.DyedSlotDemo)
			&& !(entry.display() instanceof ShapelessCraftingRecipeDisplay shapeless
				&& shapeless.ingredients().size() != entry.craftingRequirements().orElseThrow().size());
	}

	/**
	 * Whether the recipe is one to craft with, and the grid is large enough for it, as vanilla decides which ones to show
	 * ({@code CraftingRecipeBookComponent.canDisplay}).
	 */
	private static boolean fits(RecipeDisplay display, int width, int height) {
		return switch (display) {
			case ShapedCraftingRecipeDisplay shaped -> shaped.width() <= width && shaped.height() <= height;
			case ShapelessCraftingRecipeDisplay shapeless -> shapeless.ingredients().size() <= width * height;
			default -> false; // for a furnace, a smithing table or a stonecutter
		};
	}

	private static List<Recipe.Need> needs(List<Ingredient> ingredients, List<ItemStack> materials, ContextMap context, Predicate<Ingredient> back) {
		Map<Ingredient, Integer> amounts = new LinkedHashMap<>();
		for (Ingredient ingredient : ingredients) amounts.merge(ingredient, 1, Integer::sum);
		return amounts.entrySet().stream().map(amount -> new Recipe.Need(name(amount.getKey().display(), context), amount.getValue(),
			materials.stream().filter(amount.getKey()).mapToInt(ItemStack::getCount).sum(), back.test(amount.getKey()))).toList();
	}

	private static String name(SlotDisplay ingredient, ContextMap context) {
		String tag = ingredient instanceof SlotDisplay.TagSlotDisplay tagged
			? tagged.tag().unwrapKey().map(key -> key.location().toShortString()).orElse(null) : null;
		return Recipe.Need.name(tag, ingredient.resolveForStacks(context).stream()
			.map(item -> BuiltInRegistries.ITEM.getKey(item.getItem()).toShortString()).toList());
	}
}
