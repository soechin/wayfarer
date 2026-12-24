package wayfarer.core.repairing;

import java.util.stream.Stream;

/**
 * What the AI wants of an anvil.
 *
 * @param item        what to change
 * @param with        what to use up for that, or null for nothing
 * @param repairs     whether {@code with} is what such an item is repaired with, such as iron ingots for an iron sword
 * @param most        how many of that to use up at most, or null for as many as it takes
 * @param enchantment what the enchanted book must hold, such as {@code mending}, with the level {@code sharpness:5}, or several with commas in
 *                    between; or null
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
		return enchantment == null || Stream.of(enchantment.split(",")).map(wanted -> wanted.strip().replaceFirst("^minecraft:", ""))
			.allMatch(wanted -> book.enchantments().stream().anyMatch(held -> held.equals(wanted) || held.startsWith(wanted + ":")));
	}
}
