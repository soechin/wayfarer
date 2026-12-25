package wayfarer.core.repairing;

import wayfarer.core.items.Levels;
import wayfarer.core.items.Stack;
import wayfarer.core.result.Count;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;

/** What goes into an anvil, why nothing does, why the player does not take what comes out, and what the replies say. */
public final class AnvilRules {
	/** Vanilla: one ingot or the like repairs this part of all uses ({@code AnvilMenu.createResult}). */
	private static final int QUARTERS = 4;
	/** Vanilla: two equal levels make the next one, and of two others the higher one stays ({@code AnvilMenu.createResult}). */
	private static final String BETTER_BOOK = "use a book with an enchantment that fits the item and goes with its other enchantments, and that the item lacks, "
		+ "has at a lower level, or has at the same level, which gives the next level up to the highest";

	/** To repair: the one that would be missed most, and then the one that needs it most. */
	private static final Comparator<Piece> TO_REPAIR = Comparator.comparingInt((Piece piece) -> -piece.enchantments().size())
		.thenComparingInt(piece -> -piece.worn());
	/** To join something with: vanilla keeps the name of this one. */
	private static final Comparator<Piece> TO_KEEP = Comparator.comparing(Piece::hasName).reversed().thenComparing(Piece::stack, Stack.BEST_FIRST);
	/** To name: one that has a name already may have it for a reason. */
	private static final Comparator<Piece> TO_NAME = Comparator.comparing(Piece::hasName).thenComparing(Piece::stack, Stack.BEST_FIRST);

	private AnvilRules() {
	}

	/**
	 * Why the order cannot be meant like that, whatever the player carries, or null.
	 *
	 * @param allowed the name without the characters that the game does not allow in one
	 * @param longest how many characters a name can have
	 */
	public static ToolResult invalid(AnvilOrder order, String allowed, int longest) {
		if (order.with() == null && order.name() == null) {
			return invalid("with and name are both missing", "give with= to repair, join or enchant the item, name= to give it a name, or both");
		}
		ToolResult count = Count.refusal("count", order.most());
		if (count != null) return count;
		if (order.enchantment() != null && !order.withBook()) {
			return invalid("enchantment is only for with=enchanted_book", "leave enchantment out, or give with=enchanted_book");
		}
		if (order.name() == null) return null;
		if (!order.name().equals(allowed)) {
			return invalid("the name has a character that the game does not allow in one", "write the name in one line, and leave out \u00a7");
		}
		int length = order.name().length();
		return length > longest ? invalid("the name has " + length + " characters, and the game allows " + longest, "give a shorter name") : null;
	}

	private static ToolResult invalid(String reason, String hint) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, hint);
	}

	/** What to put in. Something with a name is never used up, because the player keeps it for something. */
	public static Choice choose(AnvilOrder order, List<Piece> carried) {
		List<Integer> same = BenchRules.all(carried, piece -> piece.is(order.item()));
		if (same.isEmpty()) return Choice.refused(BenchRules.none(order.item()));
		if (order.with() == null) return toName(order, carried);
		boolean joins = order.withItsLike() && carried.get(same.getFirst()).lasts() != null;
		if (!order.repairs() && !order.withBook() && !joins) {
			return refused(ErrorCode.NOT_ALLOWED, "an anvil does nothing with " + order.item() + " and " + order.with(),
				"give with= the material of the item, such as iron_ingot for iron_pickaxe; or with=enchanted_book; or, for an item that wears out, with= the same "
					+ "id as item");
		}
		if (order.repairs() && same.stream().allMatch(i -> carried.get(i).worn() == 0)) {
			return refused(ErrorCode.NOT_ALLOWED, "the " + order.item() + " you carry is as good as new", "use it as it is");
		}
		int first = order.repairs() ? BenchRules.best(BenchRules.all(carried, piece -> piece.is(order.item()) && piece.worn() > 0), carried, TO_REPAIR)
			// Of two books, both have to be the one.
			: BenchRules.best(BenchRules.all(carried, piece -> piece.is(order.item()) && (!order.withItsLike() || order.isTheBook(piece))), carried, TO_KEEP);
		List<Integer> seconds = BenchRules.all(carried, piece -> usable(order, piece)).stream().filter(i -> i != first).toList();
		if (seconds.isEmpty()) {
			return refused(ErrorCode.NO_ITEM, "you carry no " + (order.withItsLike() ? "second " : "") + order.with()
				+ (order.enchantment() == null ? "" : " with " + order.enchantment()) + " that may be used up", BenchRules.GET);
		}
		List<String> books = kinds(order, seconds.stream().map(carried::get).toList());
		if (order.withBook() && books.size() > 1) {
			return refused(ErrorCode.NOT_ALLOWED, "you carry several kinds of enchanted_book: " + String.join("; ", books),
				"choose the book that you want, and call it again with enchantment= what that one holds, written as in this list, for example enchantment="
					+ books.getFirst());
		}
		int second = BenchRules.best(seconds, carried, Comparator.comparing(Piece::stack, order.repairs() ? Comparator.comparingInt(stack -> -stack.count())
			: Stack.LEAST_MISSED_FIRST));
		int count = order.repairs() ? Math.min(needed(carried.get(first)), Math.min(carried.get(second).stack().count(),
			order.most() == null ? Integer.MAX_VALUE : order.most())) : 1;
		return new Choice(null, first, second, count, new Choice.Sign("carried",
			BenchRules.count(carried, piece -> piece.is(order.with()) && !piece.hasName())));
	}

	private static boolean usable(AnvilOrder order, Piece piece) {
		return piece.is(order.with()) && !piece.hasName() && order.isTheBook(piece);
	}

	/**
	 * The different books that can be meant, by what they hold. Of those with the enchantment that the AI asks for, only the ones that hold the
	 * least besides it: it can tell each of the others by something else.
	 */
	private static List<String> kinds(AnvilOrder order, List<Piece> books) {
		int fewest = books.stream().mapToInt(book -> book.enchantments().size()).min().orElseThrow();
		return books.stream().map(Piece::enchantments).filter(held -> order.enchantment() == null || held.size() == fewest)
			.map(held -> String.join(",", held)).distinct().toList();
	}

	private static Choice toName(AnvilOrder order, List<Piece> carried) {
		List<Integer> others = BenchRules.all(carried, piece -> piece.is(order.item()) && !order.name().equals(piece.name()));
		if (others.isEmpty()) return Choice.refused(sameName(order));
		return new Choice(null, BenchRules.best(others, carried, TO_NAME), -1, 0, new Choice.Sign("has_name",
			BenchRules.count(carried, piece -> piece.is(order.item()) && order.name().equals(piece.name()))));
	}

	/** How many ingots or the like it takes until it is as good as new. Vanilla rounds the quarter down, so it can take five. */
	private static int needed(Piece piece) {
		int each = Math.max(1, piece.lasts() / QUARTERS);
		return (piece.worn() + each - 1) / each;
	}

	/** The name to tell the game, which it gives to whatever comes out: the new one, or the one that it has now; empty for none. */
	public static String name(AnvilOrder order, Piece before) {
		if (order.name() != null) return order.name();
		return before.hasName() ? before.name() : "";
	}

	private static Choice refused(ErrorCode code, String reason, String hint) {
		return Choice.refused(ToolResult.error(code, reason, hint));
	}

	private static ToolResult sameName(AnvilOrder order) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "the " + order.item() + " you carry is called that already", "use it as it is, or give another name");
	}

	/**
	 * Why there is nothing to take out, or nothing worth it, or null.
	 *
	 * @param before what it is now
	 * @param makes  what comes out, or null for nothing
	 * @param cost   how many levels it takes; vanilla has one, too, when nothing comes out because it is too expensive
	 *               ({@code AnvilMenu.createResult})
	 */
	public static ToolResult useless(AnvilOrder order, Piece before, Piece makes, int cost) {
		if (makes == null && cost > 0) {
			return ToolResult.error(ErrorCode.NOT_ALLOWED, "it would cost " + cost + " levels, which is too expensive for an anvil",
				"put this " + order.item() + " into a chest first, then call it again for another one that was never repaired or enchanted at an anvil, for example "
					+ "a newly crafted one; each repair and each enchantment at an anvil makes the next one for the same item cost more");
		}
		if (order.with() == null) return makes == null ? sameName(order) : null;
		boolean changes = makes != null && (makes.worn() < before.worn() || !makes.enchantments().equals(before.enchantments()));
		return changes ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, order.with() + " would change nothing about the " + order.item(),
			order.withBook() ? BETTER_BOOK : BenchRules.LATER);
	}

	/**
	 * Why the player cannot pay for it, or null.
	 *
	 * @param unlimited whether it costs them nothing. Vanilla: in creative mode ({@code AnvilMenu.mayPickup}, {@code onTake})
	 */
	public static ToolResult tooExpensive(Choice choice, int cost, int level, boolean unlimited) {
		return unlimited || level >= cost ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, "its cost in levels is " + cost + ", and you have " + level,
			Levels.GET + (choice.count() > 1 ? "; or call it with a lower count, which costs less" : ""));
	}

	/** The reply that tells what would come out. */
	public static ToolResult offered(AnvilOrder order, Choice choice, Piece before, Piece makes, int cost, int level) {
		Kv reply = makes.put(Kv.of("OK").put("done", false)).put("named", order.name() == null ? null : true).put("uses_now", before.stack().uses())
			.put("costs_levels", cost).put("level", level);
		if (order.with() != null) reply.put("takes", order.with()).put("n", choice.count());
		return ToolResult.ok(choice.sign().put(reply));
	}

	/**
	 * The reply after it.
	 *
	 * @param anvil   what the block is now, or null when it broke
	 * @param damaged whether it got worse from this
	 */
	public static ToolResult done(AnvilOrder order, Choice choice, Piece makes, int level, String anvil, boolean damaged) {
		Kv reply = makes.put(Kv.of("OK").put("done", true)).put("named", order.name() == null ? null : true).put("level", level);
		if (order.with() != null) reply.put("took", order.with()).put("n", choice.count());
		return ToolResult.ok(reply.put("anvil", anvil == null ? "broken" : anvil).put("damaged", damaged ? true : null));
	}
}
