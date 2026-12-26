package wayfarer.core.building;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Objects;

/**
 * What the AI is told of a design when a call is over.
 *
 * @param all     how many blocks it has
 * @param built   how many the call has placed
 * @param left    those that are still to be placed
 * @param needs   what the whole design takes, see {@link Need#of}
 * @param helpers helper blocks that are still there
 */
public record BuildReport(int all, int built, List<BlockLines.Block> left, List<Need> needs, List<BlockLines.Block> helpers) {
	/**
	 * The reply when the work has ended by itself.
	 *
	 * @param stop     why no further block was begun, or null if there was nothing more to do
	 * @param pos      where the player is
	 * @param closedIn whether no way leads out from there
	 */
	public ToolResult told(Stop stop, String pos, boolean closedIn) {
		if (built == 0 && !left.isEmpty()) return nothing(stop, pos);
		Kv first = Kv.of("OK").put("built", built).put("already_there", built == 0 ? all : null).put("left", left.isEmpty() ? null : left.size())
			.put("stopped", left.isEmpty() || stop == null ? null : stop.word()).put("pos", pos).put("closed_in", closedIn ? true : null);
		return ToolResult.ok(first + BlockLines.section("left", BlockLines.of(left)) + BlockLines.section("missing", missing(needs))
			+ BlockLines.section("helper_blocks", BlockLines.of(helpers)));
	}

	/** The error when not a single one was placed, with what kept the first one out. */
	private ToolResult nothing(Stop stop, String pos) {
		boolean noBlocks = stop == Stop.NO_BLOCKS;
		String kept = noBlocks ? null : left.stream().map(BlockLines.Block::why).filter(Objects::nonNull).findFirst().orElse(null);
		String why = kept != null ? kept : stop == null ? "none of them was reached" : stop.reason();
		String hint = noBlocks ? "get what is missing, then call build again with the same arguments" : BuildRules.hint(why);
		return ToolResult.error(ErrorCode.NOT_BUILT, "no block was placed, and " + left.size() + (left.size() == 1 ? " is" : " are") + " left: " + why
			+ (noBlocks ? "; missing: " + String.join(", ", missing(needs)) : "") + "; you are at " + pos + BlockLines.helpers(helpers), hint);
	}

	/** The error with what was done before it. */
	public ToolResult addTo(ToolResult error) {
		return error.adding("; so far built=" + built + " left=" + left.size() + BlockLines.helpers(helpers));
	}

	/**
	 * The reply when the AI only wants to know how many blocks it takes.
	 *
	 * @param notLoaded how many of its places the game does not know from here, so that they count as still to be placed
	 * @param again     whether to tell the design, too, because the AI may have forgotten it
	 */
	public static ToolResult counted(Blueprint design, List<Need> needs, int notLoaded, boolean again) {
		int left = needs.stream().mapToInt(Need::left).sum();
		Kv first = Kv.of("OK").put("blocks", design.blocks().size()).put("left", left > 0 ? left : null).put("not_loaded", notLoaded > 0 ? notLoaded : null);
		List<String> needed = needs.stream().map(need -> Kv.of(need.item()).put("n", need.all()).put("left", need.left()).put("carried", need.carried()).toString()).toList();
		return ToolResult.ok(first + BlockLines.section("needed", needed) + BlockLines.section("missing", missing(needs))
			+ BlockLines.section("design", again ? design.lines() : List.of()));
	}

	private static List<String> missing(List<Need> needs) {
		return needs.stream().filter(need -> need.missing() > 0).map(need -> Kv.of(need.item()).put("n", need.missing()).toString()).toList();
	}
}
