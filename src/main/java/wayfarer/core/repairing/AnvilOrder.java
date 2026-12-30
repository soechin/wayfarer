package wayfarer.core.repairing;

import wayfarer.core.items.EnchantmentWish;

/**
 * What the AI wants of an anvil.
 *
 * @param item        what to change
 * @param with        what to use up for that, or null for nothing
 * @param repairs     whether {@code with} is what such an item is repaired with, such as iron ingots for an iron sword
 * @param most        how many of that to use up at most, or null for as many as it takes
 * @param enchantment what the enchanted book must hold, see {@link EnchantmentWish}, or null
 * @param name        the name to give it, or null for none
 */
public record AnvilOrder(String item, String with, boolean repairs, Integer most, String enchantment, String name) {
	private static final String BOOK = "enchanted_book";

	boolean withBook() {
		return BOOK.equals(with);
	}

	boolean withItsLike() {
		return item.equals(with);
	}

	/** Whether the book holds everything that it must hold. */
	boolean isTheBook(Piece book) {
		return EnchantmentWish.fits(enchantment, book.enchantments());
	}
}
