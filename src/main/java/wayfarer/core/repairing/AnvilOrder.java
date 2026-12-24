package wayfarer.core.repairing;

/**
 * What the AI wants of an anvil.
 *
 * @param item        what to change
 * @param with        what to use up for that, or null for nothing
 * @param repairs     whether {@code with} is what such an item is repaired with, such as iron ingots for an iron sword
 * @param most        how many of that to use up at most, or null for as many as it takes
 * @param enchantment one that the enchanted book must have, such as {@code mending}, or null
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

	/** Whether the book holds the enchantment that it must have. */
	boolean isTheBook(Piece book) {
		return enchantment == null || book.enchantments().stream().anyMatch(held -> held.startsWith(enchantment.replaceFirst("^minecraft:", "") + ":"));
	}
}
