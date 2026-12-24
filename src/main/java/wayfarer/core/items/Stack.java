package wayfarer.core.items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * A stack of items, such as one in the inventory, out of which some or all can be taken.
 *
 * @param enchantments how many enchantments it has
 * @param uses         how often it can still be used before it breaks, or null if it does not wear out
 */
public record Stack(String id, int count, int enchantments, Integer uses) {
	/** Design choice: small stacks first, because that empties the most slots. */
	private static final Comparator<Stack> SMALL_FIRST = Comparator.comparingInt(Stack::count);
	/**
	 * What to part with. Things that wear out do not stack, so of those the plainest and then the most worn one comes first. Cost: neither
	 * the level of an enchantment nor a name that the player gave it matters.
	 */
	public static final Comparator<Stack> LEAST_MISSED_FIRST = SMALL_FIRST.thenComparingInt(Stack::enchantments).thenComparingInt(Stack::lasts);
	/** What to get, the other way round and at the same cost. */
	public static final Comparator<Stack> BEST_FIRST = SMALL_FIRST.thenComparing(Stack::enchantments, Comparator.reverseOrder())
		.thenComparing(Stack::lasts, Comparator.reverseOrder());

	/** So many items out of the stack with that index. */
	public record Part(int stack, int count) {
	}

	private int lasts() {
		return uses == null ? Integer.MAX_VALUE : uses;
	}

	/** How many of the item there are. */
	public static int count(List<Stack> stacks, String item) {
		return stacks.stream().filter(stack -> stack.id.equals(item)).mapToInt(Stack::count).sum();
	}

	/**
	 * Takes so many of the item, or all if there are fewer.
	 *
	 * @param first which stacks come first; of equal ones the first in the list does
	 */
	public static List<Part> take(List<Stack> stacks, String item, int count, Comparator<Stack> first) {
		List<Integer> order = IntStream.range(0, stacks.size()).filter(i -> stacks.get(i).id.equals(item)).boxed()
			.sorted(Comparator.comparing(stacks::get, first)).toList();
		List<Part> parts = new ArrayList<>();
		int left = count;
		for (int stack : order) {
			int taken = Math.min(left, stacks.get(stack).count);
			if (taken > 0) parts.add(new Part(stack, taken));
			left -= taken;
		}
		return parts;
	}
}
