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
			.filter(entry -> fits(entry.display(), TABLE_SIZE, TABLE_SIZE) && entry.craftingRequirements().isPresent())
			.filter(entry -> entry.display().result().resolveForFirstStack(context).is(item))
			.map(entry -> recipe(entry, !fits(entry.display(), player.inventoryMenu.getGridWidth(), player.inventoryMenu.getGridHeight()),
				materials, context)).toList();
	}

	private static Recipe recipe(RecipeDisplayEntry entry, boolean table, List<ItemStack> materials, ContextMap context) {
		List<Ingredient> ingredients = entry.craftingRequirements().orElseThrow();
		// As the server counts it, which does not use one item for two ingredients.
		StackedContents<Holder<Item>> contents = new StackedContents<>();
		materials.forEach(stack -> contents.account(stack.typeHolder(), stack.getCount()));
		return new Recipe(entry.id().index(), table, entry.display().result().resolveForFirstStack(context).getCount(),
			contents.tryPickAll(ingredients, Integer.MAX_VALUE, null), needs(ingredients, materials, context));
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

	private static List<Recipe.Need> needs(List<Ingredient> ingredients, List<ItemStack> materials, ContextMap context) {
		Map<Ingredient, Integer> amounts = new LinkedHashMap<>();
		for (Ingredient ingredient : ingredients) amounts.merge(ingredient, 1, Integer::sum);
		return amounts.entrySet().stream().map(amount -> new Recipe.Need(name(amount.getKey().display(), context), amount.getValue(),
			materials.stream().filter(amount.getKey()).mapToInt(ItemStack::getCount).sum())).toList();
	}

	private static String name(SlotDisplay ingredient, ContextMap context) {
		String tag = ingredient instanceof SlotDisplay.TagSlotDisplay tagged
			? tagged.tag().unwrapKey().map(key -> key.location().toShortString()).orElse(null) : null;
		return Recipe.Need.name(tag, ingredient.resolveForStacks(context).stream()
			.map(item -> BuiltInRegistries.ITEM.getKey(item.getItem()).toShortString()).toList());
	}
}
