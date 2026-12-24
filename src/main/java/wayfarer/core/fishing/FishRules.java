package wayfarer.core.fishing;

import wayfarer.core.items.Stack;
import wayfarer.core.observe.Durability;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** With which rod to fish, and what to say when that is not possible. */
public final class FishRules {
	/** Design choice: a stack of fish, more than one call has the time for. Cost: none, a call that ends before that is followed by another. */
	public static final int MAX_COUNT = 64;
	private static final String ROD = "fishing_rod";
	/**
	 * Vanilla: a catch takes one use, and two when the bobber is on the ground, as where a bite pulls it to the bottom of water that is one block
	 * deep. A mob that gets in the way takes the most, five ({@code FishingHook.retrieve}). Design choice: a rod that could break is left. Cost: a
	 * plain one catches up to five fewer than it could.
	 */
	private static final int LAST_USES = 5;
	private static final String CRAFT = "craft one from 3 stick and 2 string";
	private static final String ELSEWHERE = "go to another place on the shore, with nothing between you and the water, and call fish again";

	/**
	 * The rod to fish with.
	 *
	 * @param stack  its index, or -1 if there is none
	 * @param answer why there is none, or null
	 */
	public record Choice(int stack, ToolResult answer) {
	}

	private FishRules() {
	}

	/**
	 * Why the player cannot fish for so many, or null.
	 *
	 * @param count what the AI has said, or null
	 */
	public static ToolResult count(Integer count) {
		return count == null || count >= 1 && count <= MAX_COUNT ? null
			: ToolResult.error(ErrorCode.INVALID_ARGUMENT, "count must be from 1 to " + MAX_COUNT);
	}

	/**
	 * Of the rods that are not about to break, the one with the most enchantments, which bring bites sooner, better catches or less wear. Of
	 * equal ones the one in hand is taken, then the first.
	 */
	public static Choice rod(List<Stack> carried, int inHand) {
		List<Integer> rods = IntStream.range(0, carried.size()).filter(i -> carried.get(i).id().equals(ROD)).boxed().toList();
		if (rods.isEmpty()) return new Choice(-1, ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + ROD, CRAFT));
		Comparator<Integer> order = Comparator.comparing((Integer i) -> -carried.get(i).enchantments()).thenComparing(i -> i != inHand);
		return rods.stream().filter(i -> lasts(carried.get(i))).min(order).map(i -> new Choice(i, null))
			.orElseGet(() -> new Choice(-1, ToolResult.error(ErrorCode.NO_ITEM, "the " + ROD + " you carry is about to break, and one with enchantments"
				+ " keeps its last " + Durability.LAST_USES + " uses for a repair", "repair it, or " + CRAFT)));
	}

	private static boolean lasts(Stack rod) {
		return rod.uses() == null || rod.uses() > LAST_USES && !Durability.toRepair(false, rod.enchantments() > 0, rod.uses());
	}

	/** The answer when there is no empty inventory slot for a catch. */
	static ToolResult noRoom() {
		return ToolResult.error(ErrorCode.NOT_CAUGHT, "there is no room for a catch in the inventory", "drop or place something you carry first");
	}

	/** The answer when the player swims, falls or is under water. */
	public static ToolResult noFooting() {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "you can only fish while you stand on something or ride, with your head above water",
			"go to the shore with goto, and call fish again");
	}

	/** The answer when there is no water. */
	public static ToolResult noWater() {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "there is no still water with air above it within " + Bobber.REACH + " blocks of you, at most as high as "
			+ "your eyes", "find_blocks tells where water is; go to its shore with goto");
	}

	/** The answer when there is some, the nearest at {@code pos}, but none that a cast gets into for sure and from which a catch gets to the player. */
	public static ToolResult noWay(String pos) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "you cannot fish well from here: the bobber may miss the water, the nearest of which is at " + pos
			+ ", or its bank may hold back what you catch", "stand right at the edge of the water, not high above it, with nothing in between, and call"
			+ " fish again; if you do, look for wider water");
	}

	/** The answer when the bobber is on a block, or did not come down. */
	public static ToolResult ashore(String block, String pos) {
		return ToolResult.error(ErrorCode.NOT_CAUGHT, "the bobber landed at " + pos + " on " + block + " and not in the water", ELSEWHERE);
	}

	/** The answer when the bobber is stuck in a mob or an item. */
	public static ToolResult hooked(String entity, String pos) {
		return ToolResult.error(ErrorCode.NOT_CAUGHT, "the bobber did not get into the water, but caught this at " + pos + ": " + entity,
			"wait until it is out of the way, or fish from another place on the shore");
	}
}
