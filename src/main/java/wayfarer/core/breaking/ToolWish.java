package wayfarer.core.breaking;

import wayfarer.core.items.EnchantmentWish;

import java.util.List;

/**
 * With what the AI wants a block to be broken.
 *
 * @param item        id of the tool, or null for a tool of any kind
 * @param enchantment what it has to have, see {@link EnchantmentWish}, or null
 */
public record ToolWish(String item, String enchantment) {
	/** The AI leaves the choice to the player. */
	public static final ToolWish ANY = new ToolWish(null, null);

	public ToolWish {
		if (item != null) item = item.strip().replaceFirst("^minecraft:", "");
	}

	public boolean isAny() {
		return equals(ANY);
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

	/** As a part of a sentence, such as {@code diamond_pickaxe with fortune:3}. */
	String text() {
		return (item == null ? "tool" : item) + (enchantment == null ? "" : " with " + enchantment);
	}
}
