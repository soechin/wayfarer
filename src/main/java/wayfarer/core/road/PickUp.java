package wayfarer.core.road;

import wayfarer.core.breaking.Drops;
import wayfarer.core.breaking.Drops.Item;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** How long the player picks up what an action has made drop, and what the AI is told of it. */
public final class PickUp {
	/**
	 * Design choice: when to go for no further item. Derived: with 4.63 ticks for a block they walk 65 blocks in that time, so twice to the farthest thing they know
	 * of, 16 blocks away, and back. What a block drops lies within 3 blocks to a side. Cost: of many items that lie far apart, some are left.
	 */
	public static final int LAST_START = 15 * WaitLimits.SECOND;
	/** Design choice: when to end it wherever the player is, so that the way back from the last item takes as long as all before it. */
	public static final int MAX_TICKS = 2 * LAST_START;

	private PickUp() {
	}

	/**
	 * Why something still lies there.
	 *
	 * @param fits whether the inventory has room for it
	 * @param way  whether a way leads there and back
	 * @param time whether there was time to go for it
	 */
	public static String why(boolean fits, boolean way, boolean time) {
		if (!fits) return "there is no room for it in the inventory";
		if (!way) return "there is no safe way there and back";
		return time ? "you did not get to it" : "the time for one call was over";
	}

	/**
	 * The reply to an action that is done.
	 *
	 * @param done what the action has replied
	 * @param you  where the player is now if that is not where they were at first, or null
	 */
	public static String told(ToolResult done, String you) {
		return Kv.of(done.text()).put("you", you).toString();
	}

	/**
	 * The same with what it has made drop.
	 *
	 * @param got   a line for each kind of item that the player has more of
	 * @param lying one for each that they have not got
	 */
	public static String told(ToolResult done, String you, List<String> got, List<String> lying) {
		return told(done, you) + "\n" + Section.of(Kv.of("got").put("none", got.isEmpty() ? true : null), got)
			+ (lying.isEmpty() ? "" : "\n" + Section.of(Kv.of("drops"), lying));
	}

	/**
	 * The same in one line, for the news about something that the player has done by themselves: only the kinds, and the places of all that still lies there.
	 *
	 * @param got   the kinds of items that the player has more of
	 * @param lying what they have not got
	 */
	public static String inShort(ToolResult done, List<String> got, List<Item> lying) {
		Kv line = Kv.of(done.text()).put("got", list(got.stream()));
		return Drops.places(line.put("drops", list(lying.stream().map(Item::kind))), lying).toString();
	}

	private static String list(Stream<String> kinds) {
		String list = kinds.distinct().collect(Collectors.joining(","));
		return list.isEmpty() ? null : list;
	}
}
