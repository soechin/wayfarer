package wayfarer.core.dropping;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Which of the stacks that the player carries they throw away, and which way, so that they do not pick it up again. */
public final class DropRules {
	/**
	 * A stack in the inventory.
	 *
	 * @param enchantments how many enchantments it has
	 * @param uses         how often it can still be used before it breaks, or null if it does not wear out
	 */
	public record Stack(String id, int count, int enchantments, Integer uses) {
		/**
		 * Design choice: small stacks first, because that empties the most slots. Things that wear out do not stack, so of those the plainest
		 * and then the most worn one comes first. Cost: neither the level of an enchantment nor a name that the player gave it matters.
		 */
		private static final Comparator<Stack> LEAST_MISSED_FIRST = Comparator.comparingInt(Stack::count).thenComparingInt(Stack::enchantments)
			.thenComparingInt(stack -> stack.uses == null ? 0 : stack.uses);
	}

	/** So many items out of the stack with that index. */
	public record Part(int stack, int count) {
	}

	/**
	 * What to throw away.
	 *
	 * @param answer the reply when the player does not carry it, otherwise null
	 * @param parts  what of which stack among those carried; empty with an answer
	 */
	public record Choice(ToolResult answer, List<Part> parts) {
	}

	/**
	 * Where a throw in one direction comes down.
	 *
	 * @param pos       the block it lies in
	 * @param distance  from there to where it was to go, or to the player when it may go anywhere
	 * @param comesBack whether it can lie so close that the player picks it up again
	 */
	public record Landing(String pos, double distance, boolean comesBack) {
	}

	/**
	 * Which way to throw.
	 *
	 * @param answer  the reply when it would come back whichever way it is thrown, otherwise null
	 * @param landing the index of the landing among those possible; -1 with an answer
	 */
	public record Way(ToolResult answer, int landing) {
	}

	private DropRules() {
	}

	/**
	 * Takes as many as asked for, or none.
	 *
	 * @param item    the id of what to throw away
	 * @param count   how many of it, or null for all
	 * @param carried every stack in the inventory
	 */
	public static Choice choose(String item, Integer count, List<Stack> carried) {
		List<Integer> stacks = IntStream.range(0, carried.size()).filter(i -> carried.get(i).id().equals(item)).boxed()
			.sorted(Comparator.comparing(carried::get, Stack.LEAST_MISSED_FIRST)).toList();
		int all = stacks.stream().mapToInt(stack -> carried.get(stack).count()).sum();
		if (all == 0) return refused("you carry no " + item + " in the inventory", "call get_status to see what you carry");
		if (count != null && count > all) return refused("you carry only " + all + " " + item, "leave out count to drop all of it");
		int left = count == null ? all : count;
		List<Part> parts = new ArrayList<>();
		for (int stack : stacks) {
			int taken = Math.min(left, carried.get(stack).count());
			if (taken > 0) parts.add(new Part(stack, taken));
			left -= taken;
		}
		return new Choice(null, parts);
	}

	private static Choice refused(String reason, String hint) {
		return new Choice(ToolResult.error(ErrorCode.NO_ITEM, reason, hint), List.of());
	}

	/**
	 * Of the ways on which it does not come back, takes the one that ends closest to the target, or farthest from the player without one.
	 *
	 * @param landings where it comes down, for each way it can be thrown
	 * @param target   the position it is to be thrown toward, or null for anywhere
	 */
	public static Way way(List<Landing> landings, String target) {
		Comparator<Integer> closest = Comparator.comparingDouble(way -> landings.get(way).distance());
		Comparator<Integer> best = target == null ? closest.reversed() : closest;
		List<Integer> ways = IntStream.range(0, landings.size()).boxed().sorted(best).toList();
		for (int way : ways) {
			if (!landings.get(way).comesBack()) return new Way(null, way);
		}
		String back = "it would land at " + landings.get(ways.getFirst()).pos() + ", where you would pick it up again";
		return new Way(target == null
			? ToolResult.error(ErrorCode.NOT_ALLOWED, "there is too little room around you: " + back, "go where there is more room, then call drop again")
			: ToolResult.error(ErrorCode.NOT_ALLOWED, "thrown toward " + target + ", " + back, "leave out x, y and z, or name a place farther away"), -1);
	}
}
