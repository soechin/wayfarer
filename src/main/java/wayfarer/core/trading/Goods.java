package wayfarer.core.trading;

import wayfarer.core.observe.ItemDetails;

/**
 * What one side gives in one trade.
 *
 * @param id      of the item, such as {@code bread}
 * @param count   how many of it at once
 * @param stack   how many of it fit into one slot
 * @param details which potion it is, or how it is enchanted
 */
public record Goods(String id, int count, int stack, ItemDetails details) {
	/** What the AI calls it: its id, and in brackets which potion it is or how it is enchanted, such as {@code enchanted_book[mending:1]}. */
	String name() {
		String which = details.kind() == null ? String.join(",", details.enchantments()) : details.kind();
		return which.isEmpty() ? id : id + "[" + which + "]";
	}

	/** What so many trades give of it, such as {@code bread:12}. */
	String text(int trades) {
		return name() + ":" + count * trades;
	}

	/** Whether the AI can mean it by this: only its id, its whole name, or its id with one of the enchantments, with or without the level. */
	boolean isMeantBy(String asked) {
		return asked.equals(id) || asked.equals(name()) || details.enchantments().stream()
			.anyMatch(enchantment -> asked.equals(id + "[" + enchantment + "]") || asked.equals(id + "[" + enchantment.substring(0, enchantment.lastIndexOf(':')) + "]"));
	}
}
