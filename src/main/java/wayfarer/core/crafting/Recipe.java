package wayfarer.core.crafting;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A recipe for the item to craft, as far as it matters for which one to take.
 *
 * @param id     the number of the recipe in the recipe book
 * @param table  whether it needs a crafting table, because the grid in the inventory is too small for it
 * @param makes  how many of the item one craft makes
 * @param uses   how many of the same item it uses up, such as 1 for the copy of a smithing template; 0 for most
 * @param has    how many of the item the player carries to craft with
 * @param enough for how many crafts the player carries enough
 * @param needs  what one craft uses up
 */
public record Recipe(int id, boolean table, int makes, int uses, int has, int enough, List<Need> needs) {
	/**
	 * One ingredient.
	 *
	 * @param what    its name, see {@link #name}
	 * @param n       how many of it one craft uses up
	 * @param carried how many of it the player carries
	 * @param back    whether each craft makes what the next one needs of it, as with {@link #copies}
	 */
	public record Need(String what, int n, int carried, boolean back) {
		/**
		 * Design choice: an ingredient that can be any of this many items names them all, such as the coal or charcoal of a torch.
		 * Cost: of one that can be more, the AI is told only one.
		 */
		private static final int MOST_NAMES = 3;

		/**
		 * The name of an ingredient.
		 *
		 * @param tag   the item tag that it is, or null if the recipe lists the items
		 * @param items the ids of the items it can be
		 */
		public static String name(String tag, List<String> items) {
			if (items.size() <= MOST_NAMES) return String.join(" or ", items);
			if (tag != null) return "#" + tag + " (such as " + items.getFirst() + ")";
			return items.getFirst() + " or one of " + (items.size() - 1) + " others";
		}
	}

	/** Whether a recipe with these {@link #makes} and {@link #uses} makes more of the same item. Then one craft makes what the next one needs of it. */
	public static boolean copies(int makes, int uses) {
		return uses > 0 && makes > uses;
	}

	/**
	 * Whether the server can lay out something of which the recipe makes nothing. That is so when it turns one item into another of its kind, such as
	 * a blue bundle into a red one: the server takes any that fits, also one that is red already.
	 */
	public boolean canMakeNothing(int count) {
		return uses > 0 && !copies(makes, uses) && (has > 0 || crafts(count) > 1);
	}

	/** How many crafts make {@code count} of the item. What they make above that cannot be helped. */
	public int crafts(int count) {
		return Math.ceilDiv(count, makes);
	}

	/** The recipe to make {@code count} of the item with, one without a crafting table if possible, or null if there is not enough for any. */
	public static Recipe choose(List<Recipe> recipes, int count) {
		return recipes.stream().filter(recipe -> recipe.enough >= recipe.crafts(count)).min(Comparator.comparing(Recipe::table)).orElse(null);
	}

	/** What the AI is told when there is not enough to make {@code count} of {@code item} with any of the recipes. */
	public static String missing(String item, List<Recipe> recipes, int count) {
		return item + " needs " + recipes.stream().map(recipe -> recipe.needsFor(count)).collect(Collectors.joining("; or "));
	}

	private String needsFor(int count) {
		return needs.stream().map(need -> need.what() + " n=" + need.n() * (need.back() ? 1 : crafts(count)) + " (you carry " + need.carried() + ")")
			.collect(Collectors.joining(", "));
	}
}
