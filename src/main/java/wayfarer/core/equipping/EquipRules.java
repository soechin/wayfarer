package wayfarer.core.equipping;

import wayfarer.core.observe.Durability;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Which of the things to wear that the player carries they put on, and what they may not put on or take off. */
public final class EquipRules {
	/**
	 * A stack of something to wear.
	 *
	 * @param uses         how often it can still be used before it breaks, or null if it does not wear out
	 * @param precious     whether it is made of diamond or netherite
	 * @param enchantments how many enchantments it has, without curses
	 * @param cursed       whether it cannot be taken off once it is worn
	 */
	public record Piece(String id, int count, Integer uses, boolean precious, int enchantments, boolean cursed) {
		/**
		 * The best piece of an item first. Vanilla: mobs choose by the number of enchantments, then by the damage
		 * ({@code Mob.canReplaceEqualItem}). Design choice: what is to be repaired comes last, as with tools, and curses do not count.
		 * Cost: neither the level of an enchantment nor what it is good for matters.
		 */
		private static final Comparator<Piece> BEST_FIRST = Comparator.comparing(Piece::toRepair)
			.thenComparing(Piece::enchantments, Comparator.reverseOrder()).thenComparing(Piece::lasts, Comparator.reverseOrder());

		private boolean toRepair() {
			return Durability.toRepair(precious, enchantments > 0, lasts());
		}

		private int lasts() {
			return uses == null ? Integer.MAX_VALUE : uses;
		}

		private boolean isBetterThan(Piece other) {
			return BEST_FIRST.compare(this, other) < 0;
		}
	}

	/**
	 * What to put on.
	 *
	 * @param answer the reply when nothing is to be put on, because it is worn already or may not be worn; otherwise null
	 * @param piece  the index of the piece among those carried; -1 with an answer
	 */
	public record Choice(ToolResult answer, int piece) {
	}

	private EquipRules() {
	}

	/**
	 * Of several pieces, takes the best, then the first. What cannot be taken off again is never put on.
	 *
	 * <p>Vanilla: only a single item changes places with what is worn; with a larger stack nothing happens
	 * ({@code AbstractContainerMenu.doClick}, {@code ArmorSlot.getMaxStackSize}).
	 *
	 * @param item    the id of what to put on
	 * @param carried everything to wear in the inventory
	 * @param worn    what the player wears where the item belongs, or null
	 */
	public static Choice putOn(String item, List<Piece> carried, Piece worn) {
		int best = IntStream.range(0, carried.size()).filter(i -> carried.get(i).id().equals(item) && !carried.get(i).cursed())
			.boxed().min(Comparator.comparing(carried::get, Piece.BEST_FIRST)).orElse(-1);
		if (worn != null && worn.id().equals(item) && (best < 0 || !carried.get(best).isBetterThan(worn))) {
			return new Choice(wears(worn, null), -1);
		}
		if (best < 0) return new Choice(missing(item, carried), -1);
		if (worn != null && worn.cursed()) return new Choice(stuck(worn.id()), -1);
		int count = carried.get(best).count();
		if (worn != null && count > 1) {
			return new Choice(ToolResult.error(ErrorCode.NOT_ALLOWED, "your " + count + " " + item + " are in one stack, which cannot change places with the "
				+ worn.id() + " you wear", "call equip with " + worn.id() + " and take_off=true first, then call it again"), -1);
		}
		return new Choice(null, best);
	}

	/**
	 * Whether the item that {@link #putOn} chose is on. Of the same item, it is another one only when it is better, because what is worn
	 * only gets worse meanwhile.
	 *
	 * @param before what the player wore there when it was chosen, or null
	 * @param now    what they wear there now, or null
	 */
	public static boolean isOn(String item, Piece before, Piece now) {
		return now != null && now.id().equals(item) && (before == null || !before.id().equals(item) || now.isBetterThan(before));
	}

	/**
	 * Why the item cannot be taken off, or null.
	 *
	 * @param worn everything the player wears
	 */
	public static ToolResult takeOff(String item, List<Piece> worn) {
		for (Piece piece : worn) {
			if (piece.id().equals(item)) return piece.cursed() ? stuck(item) : null;
		}
		return ToolResult.error(ErrorCode.NO_ITEM, "you do not wear " + item + (worn.isEmpty() ? ", nor anything else" : "; you wear " + ids(worn)),
			"go on without taking it off, or name something you wear");
	}

	/**
	 * The reply when the player wears the piece.
	 *
	 * @param tookOff the id of what they wore before in its place, or null
	 */
	public static ToolResult wears(Piece piece, String tookOff) {
		return ToolResult.ok(Kv.of("OK").put("worn", piece.id()).put("uses", piece.uses()).put("took_off", tookOff));
	}

	private static ToolResult missing(String item, List<Piece> carried) {
		if (carried.stream().anyMatch(piece -> piece.id().equals(item))) {
			return ToolResult.error(ErrorCode.NOT_ALLOWED, item + " has the curse of binding: once you wear it, you cannot take it off again",
				"name another piece to wear");
		}
		String get = "get it first, for example with craft";
		return carried.isEmpty() ? ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + item + ", nor anything else to wear", get)
			: ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + item + "; you carry to wear: " + ids(carried), "name one of these, or " + get);
	}

	private static ToolResult stuck(String worn) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "the " + worn + " you wear has the curse of binding, so you cannot take it off",
			"leave it on until it breaks");
	}

	private static String ids(List<Piece> pieces) {
		return pieces.stream().map(Piece::id).distinct().collect(Collectors.joining(", "));
	}
}
