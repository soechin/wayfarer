package wayfarer.core.breaking;

import wayfarer.core.items.EnchantmentWish;

import java.util.List;

/**
 * With what the AI wants a block to be broken.
 *
 * @param item        id of the tool, or null for a tool of any kind
 * @param enchantment what it has to have, see {@link EnchantmentWish}, or null
 * @param only        whether nothing but such a tool will do
 */
public record ToolWish(String item, String enchantment, boolean only) {
	/** The AI leaves the choice to the player. */
	public static final ToolWish ANY = new ToolWish(null, null);

	public ToolWish {
		if (item != null) item = item.strip().replaceFirst("^minecraft:", "");
	}

	/** What the AI has asked for. Both are null when it leaves the choice to the player. */
	public ToolWish(String item, String enchantment) {
		this(item, enchantment, item != null || enchantment != null);
	}

	/** Whether the player may take every tool. */
	public boolean isAny() {
		return !only;
	}

	/** The same wish for the blocks that are only in the way to those that it is for. They may be dug with every tool, and the wish tells which one goes {@link #turn first}. */
	public ToolWish forTheRest() {
		return new ToolWish(item, enchantment, false);
	}

	/**
	 * Whether it is such a tool.
	 *
	 * @param id           of a tool, not of anything else that can hold enchantments, such as a book
	 * @param enchantments those it has, such as {@code fortune:3}
	 */
	public boolean fits(String id, List<String> enchantments) {
		return (item == null || item.equals(id)) && EnchantmentWish.fits(enchantment, enchantments);
	}

	/**
	 * When it is the turn of a tool among those that {@link ToolChoice.Wear wear out} alike: the one with the lowest number goes first.
	 *
	 * <p>For the blocks that the wish is for, the plainest goes first, so that the AI can name every tool that it carries, also the plain one of two. For the others, a
	 * chosen tool goes first when it is plain, because it was chosen to spare the rest, and last when it is enchanted, because then it was chosen for what those blocks drop. Cost: a stone pickaxe that the AI has chosen digs the way to the ore slower than an iron one would.
	 *
	 * @param fits         whether it is such a tool
	 * @param enchantments how many it has
	 */
	public int turn(boolean fits, int enchantments) {
		if (only) return enchantments;
		if (item == null && enchantment == null) return 0;
		if (!fits) return 1;
		return enchantments == 0 ? 0 : 2;
	}

	/** As a part of a sentence, such as {@code diamond_pickaxe with fortune:3}. */
	String text() {
		return (item == null ? "tool" : item) + (enchantment == null ? "" : " with " + enchantment);
	}
}
