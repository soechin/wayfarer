package wayfarer.core.building;

import wayfarer.core.placing.CarriedBlocks;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * What the AI is told of a design when a call is over.
 *
 * @param built   how many blocks the call has placed
 * @param left    the places that still need one
 * @param needs   what the whole design takes, see {@link Need#of}
 * @param helpers helper blocks that are still there
 * @param open    where the doors are that the player has opened on the way and that are still open
 */
public record BuildReport(int built, List<BlockLines.Block> left, List<Need> needs, List<BlockLines.Block> helpers, List<String> open) {
	private static final String OUT = "to get out, open a fence gate or trapdoor of the building with switch_block, or take a block of it away with break_block; to"
		+ " get out of a pit, call make_path";

	/** The player stays up there when the time is up. This is for somebody who does not go on at once, but looks for shelter before that. */
	private static final String DOWN = "; to come down before that, call tear_down with the helper_blocks of this reply as blocks";

	/**
	 * The reply when the work has ended by itself.
	 *
	 * @param stop     why no further block was begun, or null if there was nothing more to do
	 * @param pos      where the player is
	 * @param closedIn whether no way leads out from there
	 */
	public ToolResult told(Stop stop, String pos, boolean closedIn) {
		if (built == 0 && !left.isEmpty()) return nothing(stop, pos);
		Kv first = Kv.of("OK").put("built", built).put("already_there", built == 0 ? all(needs) : null).put("left", left.isEmpty() ? null : left(needs))
			.put("stopped", stop == null || !goesOn(stop) ? null : stop.word()).put("pos", pos).put("left_open", open.isEmpty() ? null : String.join(";", open)).put("closed_in", closedIn ? true : null).quote("hint", next(stop, closedIn));
		return ToolResult.ok(first + BlockLines.section("left", BlockLines.of(left)) + BlockLines.section("missing", missing(needs))
			+ BlockLines.section("helper_blocks", BlockLines.of(helpers)));
	}

	private boolean goesOn(Stop stop) {
		return Unfinished.goesOn(!left.isEmpty(), !helpers.isEmpty(), stop);
	}

	/** The next steps, or null when there is none. */
	private String next(Stop stop, boolean closedIn) {
		String next = goesOn(stop) ? next(stop) : null;
		return closedIn ? next == null ? OUT : next + "; " + OUT : next;
	}

	/** The next step when some are left: for all of them after a stop that concerns them all, otherwise for the first one that something keeps out. */
	private String next(Stop stop) {
		if (stop == Stop.NO_BLOCKS) return BuildRules.MISSING;
		if (stop != null && stop.isBreak()) {
			return stop.next("call build again with the same arguments" + (left.isEmpty() ? ", which takes the helper blocks away" : helpers.isEmpty() ? "" : DOWN));
		}
		String hint = hint(why());
		return hint == null ? ErrorCode.NOT_BUILT.hint() : hint;
	}

	/** What keeps the first of them out for which there is something to say, or null. That one waits for another says something when no other does. */
	private String why() {
		return left.stream().map(BlockLines.Block::why).filter(Objects::nonNull).min(Comparator.comparing(BuildRules.waits()::equals)).orElse(null);
	}

	/** The next step after that, or null for the usual one. */
	private String hint(String why) {
		String hint = why == null ? null : BuildRules.hint(why);
		return hint == null && !missing(needs).isEmpty() ? BuildRules.MISSING : hint;
	}

	/** The error when not a single one was placed, with what kept the first one out. */
	private ToolResult nothing(Stop stop, String pos) {
		boolean noBlocks = stop == Stop.NO_BLOCKS;
		String kept = noBlocks ? null : why();
		String why = kept != null ? kept : stop == null ? "none of them was reached" : stop.reason();
		String hint = noBlocks || stop != null && stop.isBreak() && kept == null ? next(stop) : hint(why);
		return ToolResult.error(ErrorCode.NOT_BUILT, "no block was placed, and " + left(needs) + (left(needs) == 1 ? " is" : " are") + " left: " + why
			+ (noBlocks ? "; missing: " + String.join(", ", missing(needs)) : "") + "; you are at " + pos + BlockLines.helpers(helpers) + leftOpen(), hint);
	}

	/** The error with what was done before it. */
	public ToolResult addTo(ToolResult error) {
		return error.adding("; so far built=" + built + " left=" + left(needs) + BlockLines.helpers(helpers) + leftOpen());
	}

	private String leftOpen() {
		return open.isEmpty() ? "" : "; doors left open: " + String.join(", ", open);
	}

	/**
	 * The reply when the AI only wants to know how many blocks it takes.
	 *
	 * @param notLoaded how many of its places the game does not know from here and has not known before, so that they count as still to be placed
	 * @param again     whether to tell the design, too, because the AI may have forgotten it
	 */
	public static ToolResult counted(Blueprint design, List<Need> needs, int notLoaded, boolean again) {
		int left = left(needs);
		Kv first = Kv.of("OK").put("blocks", all(needs)).put("left", left > 0 ? left : null).put("not_loaded", notLoaded > 0 ? notLoaded : null);
		List<String> needed = needs.stream().map(need -> Kv.of(need.item()).put("n", need.all()).put("left", need.left()).put("carried", CarriedBlocks.told(need.carried())).toString())
			.toList();
		return ToolResult.ok(first + BlockLines.section("needed", needed) + BlockLines.section("missing", missing(needs))
			+ BlockLines.section("design", again ? design.lines() : List.of()));
	}

	/** How many blocks a design has. */
	public static int all(List<Need> needs) {
		return needs.stream().mapToInt(Need::all).sum();
	}

	/** How many of them are still to be placed. */
	public static int left(List<Need> needs) {
		return needs.stream().mapToInt(Need::left).sum();
	}

	private static List<String> missing(List<Need> needs) {
		return needs.stream().filter(need -> need.missing() > 0).map(need -> Kv.of(need.item()).put("n", need.missing()).toString()).toList();
	}
}
