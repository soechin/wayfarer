package wayfarer.core.enchanting;

import wayfarer.core.items.Stack;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Which item goes into an enchanting table, why none does, and what the replies say. */
public final class EnchantRules {
	/**
	 * A stack that the player carries.
	 *
	 * @param enchantable  whether the table takes it: it is of a kind that can be enchanted, and is not yet
	 * @param enchantments those it has, such as {@code sharpness:2}
	 */
	public record Piece(Stack stack, boolean enchantable, List<String> enchantments) {
		private boolean is(String item) {
			return stack.id().equals(item);
		}
	}

	/**
	 * Which one to put in.
	 *
	 * @param answer the reply when there is none, otherwise null
	 * @param piece  its index among those carried; -1 with an answer
	 */
	public record Choice(ToolResult answer, int piece) {
	}

	/**
	 * What the player has to pay with.
	 *
	 * @param lapis how many lapis lazuli
	 */
	public record Purse(int level, int lapis) {
	}

	private EnchantRules() {
	}

	/** Of several that can be enchanted, chooses the best: one out of the smallest stack, then the least worn, then the first. */
	public static Choice choose(String item, List<Piece> carried) {
		int best = IntStream.range(0, carried.size()).filter(i -> carried.get(i).is(item) && carried.get(i).enchantable).boxed()
			.min(Comparator.comparing(i -> carried.get(i).stack, Stack.BEST_FIRST)).orElse(-1);
		if (best >= 0) return new Choice(null, best);
		List<Piece> same = carried.stream().filter(piece -> piece.is(item)).toList();
		if (same.isEmpty()) {
			return new Choice(ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + item + " in the inventory",
				"call get_status to see what you carry; to enchant what you wear, take it off with equip first"), -1);
		}
		String enchantments = String.join(",", same.getFirst().enchantments);
		return new Choice(enchantments.isEmpty()
			? ToolResult.error(ErrorCode.NOT_ALLOWED, "an enchanting table does not enchant " + item, "enchant a tool, a weapon, armor or a book")
			: ToolResult.error(ErrorCode.NOT_ALLOWED, "the " + item + " you carry is enchanted already: " + enchantments, "enchant something else"), -1);
	}

	/**
	 * The reply that lists what the table offers for the item.
	 *
	 * @param shelves how many bookshelves count for the table
	 */
	public static ToolResult offered(String item, int shelves, List<Offer> offers, Purse purse) {
		List<String> lines = offers.stream().filter(Offer::isThere).map(Offer::line).toList();
		return ToolResult.ok(told(item, purse).put("bookshelves", shelves) + "\n"
			+ Section.of(Kv.of("offers").put("none", lines.isEmpty() ? true : null), lines));
	}

	private static Kv told(String item, Purse purse) {
		return Kv.of("OK").put("item", item).put("level", purse.level).put("lapis", purse.lapis);
	}
}
