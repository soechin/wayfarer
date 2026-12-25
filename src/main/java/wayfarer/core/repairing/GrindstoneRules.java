package wayfarer.core.repairing;

import wayfarer.core.items.Stack;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;

/** What goes into a grindstone, why nothing does, and what the replies say. */
public final class GrindstoneRules {
	/** To take the enchantments off: what has a name may have them for a reason. Between equal ones, such as two books, the levels decide. */
	private static final Comparator<Piece> TO_CLEAN = Comparator.comparing(Piece::hasName).thenComparing(Piece::stack, Stack.LEAST_MISSED_FIRST)
		.thenComparingInt(Piece::worth);

	private GrindstoneRules() {
	}

	/** @param join whether to make one out of two, and not to take the enchantments off one */
	public static Choice choose(String item, boolean join, List<Piece> carried) {
		List<Integer> same = BenchRules.all(carried, piece -> piece.is(item));
		if (same.isEmpty()) return Choice.refused(BenchRules.none(item));
		return join ? toJoin(item, carried, same) : toClean(item, carried, same);
	}

	private static Choice toClean(String item, List<Piece> carried, List<Integer> same) {
		List<Integer> some = BenchRules.all(carried, piece -> piece.is(item) && piece.worth() > 0);
		if (some.isEmpty()) {
			boolean cursed = same.stream().anyMatch(i -> !carried.get(i).enchantments().isEmpty());
			return refused(ErrorCode.NOT_ALLOWED, "the " + item + " you carry has " + (cursed ? "only curses, which a grindstone leaves" : "no enchantments"),
				"use it as it is; to make one item out of two worn ones, call it with join=true");
		}
		return new Choice(null, some.stream().min(Comparator.comparing(carried::get, TO_CLEAN)).orElseThrow(), -1, 0, new Choice.Sign("enchanted", some.size()));
	}

	/** Only plain ones, because a grindstone takes the enchantments off both, and the name of the second is lost. */
	private static Choice toJoin(String item, List<Piece> carried, List<Integer> same) {
		if (carried.get(same.getFirst()).lasts() == null) {
			return refused(ErrorCode.NOT_ALLOWED, item + " does not wear out", "name a tool, a weapon or a piece of armor that you carry twice");
		}
		List<Integer> plain = BenchRules.all(carried, piece -> piece.is(item) && !piece.hasName() && piece.enchantments().isEmpty()).stream()
			.sorted(Comparator.comparing(i -> carried.get(i).stack(), Stack.LEAST_MISSED_FIRST)).toList();
		if (plain.size() < 2) {
			return refused(ErrorCode.NO_ITEM, "you carry fewer than two " + item + " without enchantments and without a name",
				"get another one that has neither; or, when you carry two, call anvil with item=" + item + " and with=" + item + ", which costs levels and keeps "
					+ "the enchantments");
		}
		return new Choice(null, plain.get(1), plain.getFirst(), 1, new Choice.Sign("carried", plain.size()));
	}

	private static Choice refused(ErrorCode code, String reason, String hint) {
		return Choice.refused(ToolResult.error(code, reason, hint));
	}

	/**
	 * Why there is no use in what comes out, or null.
	 *
	 * @param before what it is now; of two, the better one
	 * @param makes  what comes out, or null for nothing
	 */
	public static ToolResult useless(boolean join, Piece before, Piece makes) {
		boolean changes = makes != null && (join ? makes.worn() < before.worn() : makes.enchantments().size() < before.enchantments().size());
		return changes ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, "a grindstone would not make the " + before.stack().id() + " any better",
			join ? BenchRules.LATER : "use it as it is");
	}

	/** The reply that tells what would come out. */
	public static ToolResult offered(boolean join, Choice choice, Piece before, Piece makes) {
		Kv reply = makes.put(Kv.of("OK").put("done", false));
		if (join) reply.put("uses_now", before.stack().uses()).put("takes", before.stack().id()).put("n", choice.count());
		else reply.put("takes_off", gone(before, makes)).put("xp", experience(before));
		return ToolResult.ok(choice.sign().put(reply));
	}

	/** The reply after it. */
	public static ToolResult done(boolean join, Choice choice, Piece before, Piece makes) {
		Kv reply = makes.put(Kv.of("OK").put("done", true));
		return ToolResult.ok(join ? reply.put("took", before.stack().id()).put("n", choice.count())
			: reply.put("took_off", gone(before, makes)).put("xp", experience(before)));
	}

	private static String gone(Piece before, Piece makes) {
		return String.join(",", before.enchantments().stream().filter(enchantment -> !makes.enchantments().contains(enchantment)).toList());
	}

	/** Vanilla: half of the worth, rounded up, and by chance up to as much again less one ({@code getExperienceAmount} of the result slot of {@code GrindstoneMenu}). */
	private static String experience(Piece before) {
		int least = (before.worth() + 1) / 2;
		int most = 2 * least - 1;
		return least == most ? String.valueOf(least) : least + "-" + most;
	}
}
