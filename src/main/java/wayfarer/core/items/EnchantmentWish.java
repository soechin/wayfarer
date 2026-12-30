package wayfarer.core.items;

import java.util.List;
import java.util.stream.Stream;

/**
 * The enchantments by which the AI tells items of one kind apart: one such as {@code mending}, with the level {@code sharpness:5}, or several with commas in
 * between.
 */
public final class EnchantmentWish {
	private EnchantmentWish() {
	}

	/**
	 * Whether an item has all that is asked for.
	 *
	 * @param wanted what the AI writes, or null for any item
	 * @param held   the enchantments of the item with their levels, such as {@code sharpness:2}
	 */
	public static boolean fits(String wanted, List<String> held) {
		return wanted == null || Stream.of(wanted.split(",")).map(one -> one.strip().replaceFirst("^minecraft:", ""))
			.allMatch(one -> held.stream().anyMatch(has -> has.equals(one) || has.startsWith(one + ":")));
	}
}
