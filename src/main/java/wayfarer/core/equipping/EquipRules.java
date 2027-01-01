package wayfarer.core.equipping;

import wayfarer.core.observe.Durability;
import wayfarer.core.observe.Equipment.Place;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Which of the things that the player carries they put on or take in the off hand, and what they may not put on or take off. */
public final class EquipRules {
	/**
	 * A stack of something to wear, or to hold in the off hand.
	 *
	 * @param uses         how often it can still be used before it breaks, or null if it does not wear out
	 * @param precious     whether it is made of diamond or netherite
	 * @param enchantments how many enchantments it has, without curses
	 * @param cursed       whether it cannot be taken off once it is worn. Vanilla: that holds only on the body ({@code ArmorSlot.mayPickup})
	 */
	public record Piece(String id, int count, Integer uses, boolean precious, int enchantments, boolean cursed) {
		/**
		 * The best piece of an item first. Vanilla: mobs choose by the number of enchantments, then by the damage
		 * ({@code Mob.canReplaceEqualItem}). Design choice: what is to be repaired comes last, as with tools, and curses do not count.
		 * Cost: neither the level of an enchantment nor what it is good for matters.
		 */
		private static final Comparator<Piece> BEST_FIRST = Comparator.comparing(Piece::toRepair)
			.thenComparing(Piece::enchantments, Comparator.reverseOrder()).thenComparing(Piece::lasts, Comparator.reverseOrder());
		/** Of equally good stacks the largest first. On the body there is only one of an item, so there it does not matter. */
		private static final Comparator<Piece> MOST_FIRST = BEST_FIRST.thenComparing(Piece::count, Comparator.reverseOrder());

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
	 * @param place   where the item belongs
	 * @param carried everything to wear in the inventory
	 * @param worn    what the player wears there, or null
	 */
	public static Choice putOn(String item, Place place, List<Piece> carried, Piece worn) {
		int best = IntStream.range(0, carried.size()).filter(i -> carried.get(i).id().equals(item) && !carried.get(i).cursed())
			.boxed().min(Comparator.comparing(carried::get, Piece.BEST_FIRST)).orElse(-1);
		if (worn != null && worn.id().equals(item) && (best < 0 || !carried.get(best).isBetterThan(worn))) {
			return new Choice(wears(place, worn, null), -1);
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
	 * The same for the off hand, which holds anything, and a whole stack of it. What is there already is changed only for a better one, too, not for a larger
	 * stack.
	 *
	 * @param carried everything in the inventory
	 * @param held    what is in the off hand, or null
	 */
	public static Choice hold(String item, List<Piece> carried, Piece held) {
		int best = IntStream.range(0, carried.size()).filter(i -> carried.get(i).id().equals(item))
			.boxed().min(Comparator.comparing(carried::get, Piece.MOST_FIRST)).orElse(-1);
		if (held != null && held.id().equals(item) && (best < 0 || !carried.get(best).isBetterThan(held))) return new Choice(wears(Place.OFF_HAND, held, null), -1);
		return best >= 0 ? new Choice(null, best) : new Choice(ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + item,
			"name something that you carry; get_status lists it"), -1);
	}

	/**
	 * Whether the item that {@link #putOn} or {@link #hold} chose is on. Of the same item, it is another one only when it is better, because what is worn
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
	 * @param worn everything the player wears, and what is in the off hand
	 */
	public static ToolResult takeOff(String item, List<Piece> worn) {
		for (Piece piece : worn) {
			if (piece.id().equals(item)) return piece.cursed() ? stuck(item) : null;
		}
		return ToolResult.error(ErrorCode.NO_ITEM, "you do not wear " + item + (worn.isEmpty() ? ", nor anything else" : "; you wear " + ids(worn)),
			"go on without taking it off, or name something you wear");
	}

	/**
	 * Why the item cannot be taken back from the off hand, or null.
	 *
	 * @param held what is there, or null
	 */
	public static ToolResult takeBack(String item, Piece held) {
		if (held != null && held.id().equals(item)) return null;
		return ToolResult.error(ErrorCode.NO_ITEM, "you have no " + item + " in your off hand, " + (held == null ? "which is empty" : "but " + held.id()),
			"go on without taking it back, or name what is there");
	}

	/**
	 * The reply when the player wears the piece, or has it in the off hand.
	 *
	 * @param piece   as it is there
	 * @param tookOff the id of what they had there before, or null
	 */
	public static ToolResult wears(Place place, Piece piece, String tookOff) {
		return ToolResult.ok(amount(Kv.of("OK").put(place.word(), piece.id()), piece).put("took_off", tookOff));
	}

	/** The reply when the piece is back in the inventory. */
	public static ToolResult tookOff(Piece piece) {
		return ToolResult.ok(amount(Kv.of("OK").put("took_off", piece.id()), piece));
	}

	private static Kv amount(Kv kv, Piece piece) {
		return kv.put("n", piece.count() > 1 ? piece.count() : null).put("uses", piece.uses());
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
