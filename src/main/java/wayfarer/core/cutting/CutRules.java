package wayfarer.core.cutting;

import wayfarer.core.cutting.CutOrder.Cut;
import wayfarer.core.items.Room;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;

/** What a stonecutter makes of a block, why nothing is cut, and what the replies say. */
public final class CutRules {
	private CutRules() {
	}

	/** Why a block is not cut like that, whatever the player carries, or null. {@code result} is null when the AI wants to know what can be made of it. */
	public static ToolResult unfit(String block, String result, List<Cut> cuts) {
		if (cuts.isEmpty()) {
			// Vanilla: the blocks in the stonecutting recipes.
			return ToolResult.error(ErrorCode.NO_RECIPE, "a stonecutter makes nothing out of " + block,
				"call craft for this one; a stonecutter takes for example stone, bricks, copper, concrete and packed_ice");
		}
		return result == null || cuts.stream().anyMatch(cut -> cut.result().equals(result)) ? null
			: ToolResult.error(ErrorCode.NO_RECIPE, "a stonecutter does not make " + result + " out of " + block,
				"call cut_stone without result to see what it makes of " + block);
	}

	/** The reply that lists what can be made of it. */
	public static ToolResult listed(String block, int carried, List<Cut> cuts) {
		return ToolResult.ok(Kv.of("OK").put("item", block).put("carried", carried) + "\n" + Section.of(Kv.of("results"),
			cuts.stream().sorted(Comparator.comparing(Cut::result)).map(cut -> Kv.of(cut.result()).put("n", cut.each()).toString()).toList()));
	}

	/** Why the player has too little to cut, or null. */
	public static ToolResult tooLittle(CutOrder order, int carried) {
		if (carried >= order.count()) return null;
		return ToolResult.error(ErrorCode.NO_ITEM, carried == 0 ? "you carry no " + order.block() + " in the inventory that may be cut"
			: "you carry only " + carried + " of " + order.count() + " " + order.block(), "cut fewer, or get more first; blocks with a name do not count");
	}

	/** Why not everything that comes out fits into the inventory, or null. */
	public static ToolResult noRoom(CutOrder order, int fits) {
		if (fits >= order.count() * order.cut().each()) return null;
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "you have room for only " + fits + " of " + order.makes(order.count()),
			"cut fewer, or put in, place or drop something you carry first");
	}

	/**
	 * The reply after everything was cut.
	 *
	 * @param carry how many of the result the player carries now
	 * @param left  how many blocks they could cut now
	 */
	public static ToolResult done(CutOrder order, int carry, int left) {
		return ToolResult.ok(Kv.of("OK").put("made", order.cut().result()).put("n", order.count() * order.cut().each()).put("carry", carry)
			.put("cut", order.block()).put("used", order.count()).put("left", left));
	}

	/** The error when the server has cut fewer, or none. */
	public static ToolResult partly(CutOrder order, int cut) {
		return cut == 0 ? ToolResult.error(ErrorCode.NOT_CUT, "the server did not do it, so nothing is cut; it may not allow it")
			: ToolResult.error(ErrorCode.NOT_CUT, "only " + cut + " of " + order.count() + " " + order.block() + " are cut, into " + order.makes(cut)
				+ ", because you picked up something and there was no room any more; some of it may lie on the ground",
				"make room with drop, then call cut_stone for the rest");
	}

	/**
	 * How many of what came out of the blocks the player has not got. Vanilla: when the room ends in the middle of what comes out of a block, the
	 * rest falls on the ground ({@code StonecutterMenu.quickMoveStack}).
	 *
	 * @param got how many more of it the player carries than just before that
	 */
	public static int fallen(CutOrder order, int cut, int got) {
		return Math.max(0, cut * order.cut().each() - got);
	}

	/** The error when everything was cut, but so many of what came out fell on the ground, or null when none did. */
	public static ToolResult fell(CutOrder order, int fallen) {
		return fallen == 0 ? null : ToolResult.error(ErrorCode.NOT_CUT, became(order, order.count(), fallen), Room.PICK_UP);
	}

	/** For an error that comes after the result was taken, and before the server has confirmed it. */
	public static String unconfirmed(CutOrder order, int carried) {
		return "you took the " + order.cut().result() + ", so it may be done already; it is not if you still carry " + carried + " " + order.block();
	}

	/** For an error that comes after that, or null if nothing was cut. */
	public static String confirmed(CutOrder order, int cut, int fallen) {
		return cut == 0 ? null : "before that " + became(order, cut, fallen);
	}

	private static String became(CutOrder order, int cut, int fallen) {
		return cut + " " + order.block() + " became " + order.makes(cut) + (fallen == 0 ? ""
			: ", but you picked up something and there was no room any more for " + fallen + " of them, which fell on the ground");
	}
}
