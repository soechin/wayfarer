package wayfarer.core.repairing;

import wayfarer.core.items.Stack;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** What goes into a smithing table, why nothing does, why the player does not take what comes out, and what the replies say. */
public final class SmithRules {
	private static final String HOW = "for netherite, give a diamond tool, weapon or piece of armor as item, netherite_upgrade_smithing_template as template "
		+ "and netherite_ingot as material; for a trim, give a piece of armor, a template such as coast_armor_trim_smithing_template and a material "
		+ "such as gold_ingot";

	private SmithRules() {
	}

	/** Why it cannot be meant like that, whatever the player carries, or null; each flag says whether the table takes that at its place. */
	public static ToolResult unfit(SmithOrder order, boolean item, boolean template, boolean material) {
		String wrong = Stream.of(item ? "" : order.item() + " as item", template ? "" : order.template() + " as template",
			material ? "" : order.material() + " as material").filter(Predicate.not(String::isEmpty)).collect(Collectors.joining(" or "));
		return wrong.isEmpty() ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, "a smithing table does not take " + wrong, HOW);
	}

	/** What to put in. A template or material with a name is never used up, because the player keeps it for something. */
	public static Choice choose(SmithOrder order, List<Piece> carried) {
		List<Integer> same = BenchRules.all(carried, piece -> piece.is(order.item()));
		if (same.isEmpty()) return Choice.refused(BenchRules.none(order.item()));
		int template = toUseUp(order.template(), carried);
		int material = toUseUp(order.material(), carried);
		if (template < 0 || material < 0) {
			String missing = Stream.of(template < 0 ? order.template() : "", material < 0 ? order.material() : "").filter(Predicate.not(String::isEmpty))
				.collect(Collectors.joining(" and no "));
			return Choice.refused(ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + missing + " that may be used up",
				BenchRules.GET));
		}
		// One that has this trim already would not change.
		int first = BenchRules.best(same, carried, Comparator.comparing(order::isOn).thenComparing(Piece::stack, Stack.BEST_FIRST));
		return new Choice(null, first, material, 1, template, new Choice.Sign("templates",
			BenchRules.count(carried, piece -> piece.is(order.template()) && !piece.hasName())));
	}

	private static int toUseUp(String item, List<Piece> carried) {
		return BenchRules.best(BenchRules.all(carried, piece -> piece.is(item) && !piece.hasName()), carried, Comparator.comparing(Piece::stack, Stack.LEAST_MISSED_FIRST));
	}

	/**
	 * Why there is nothing to take out, or nothing worth it, or null.
	 *
	 * @param before what it is now
	 * @param makes  what comes out, or null for nothing
	 */
	public static ToolResult useless(SmithOrder order, Piece before, Piece makes) {
		if (makes != null && !makes.equals(before)) return null;
		if (order.isOn(before)) {
			return ToolResult.error(ErrorCode.NOT_ALLOWED, "the " + order.item() + " you carry has this trim already", "use it as it is, or give another template or another material");
		}
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "a smithing table makes nothing new out of " + order.item() + " with " + order.template() + " and "
			+ order.material(), HOW);
	}

	/** The reply that tells what would come out. */
	public static ToolResult offered(SmithOrder order, Choice choice, Piece before, Piece makes) {
		return ToolResult.ok(choice.sign().put(makes.put(Kv.of("OK").put("done", false)).put("uses_now", before.stack().uses()).put("trim_now", before.trim())
			.put("takes", usedUp(order))));
	}

	/** The reply after it. */
	public static ToolResult done(SmithOrder order, Piece makes) {
		return ToolResult.ok(makes.put(Kv.of("OK").put("done", true)).put("took", usedUp(order)));
	}

	/** Vanilla: one of each ({@code SmithingMenu.onTake}). */
	private static String usedUp(SmithOrder order) {
		return order.template() + "," + order.material();
	}
}
