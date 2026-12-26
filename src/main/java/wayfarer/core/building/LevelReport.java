package wayfarer.core.building;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Objects;

/**
 * What the AI is told of an area when a call of {@code level_ground} is over.
 *
 * @param dug     how many blocks the call has dug
 * @param placed  how many it has placed in the floor
 * @param with    the ids of these
 * @param left    what is not as it should be
 * @param helpers helper blocks that are still there
 */
public record LevelReport(int dug, int placed, List<String> with, List<BlockLines.Block> left, List<BlockLines.Block> helpers) {
	/**
	 * What else there is to say.
	 *
	 * @param pos     where the player is
	 * @param above   how many natural blocks lie right on top of what gets free
	 * @param torches how many the player has put up, or null for none
	 * @param got     a line for each kind of item that has come into the inventory
	 * @param lying   a line for each kind of item that still lies there
	 */
	public record Scene(String pos, int above, Integer torches, List<String> got, List<String> lying) {
	}

	/** @param stop why no further block was begun, or null if there was nothing more to do */
	public ToolResult told(Stop stop, Scene scene) {
		boolean nothing = dug + placed == 0;
		if (nothing && !left.isEmpty()) return nothing(stop, scene.pos());
		Kv first = Kv.of("OK").put("dug", dug).put("placed", placed).put("with", with.isEmpty() ? null : String.join(",", with)).put("already_level", nothing ? true : null)
			.put("left", left.isEmpty() ? null : left.size()).put("stopped", left.isEmpty() || stop == null ? null : stop.word()).put("above", scene.above() > 0 ? scene.above() : null)
			.put("torches", scene.torches()).put("pos", scene.pos()).quote("hint", left.isEmpty() ? null : next(stop));
		return ToolResult.ok(first + BlockLines.section("got", scene.got()) + BlockLines.section("left", BlockLines.of(left)) + BlockLines.section("drops", scene.lying())
			+ BlockLines.section("helper_blocks", BlockLines.of(helpers)));
	}

	/** The next step when something is left: for all of it after a stop that concerns it all, otherwise for the first block that something keeps there. */
	private String next(Stop stop) {
		String whole = whole(stop);
		if (whole != null) return whole;
		String hint = why() == null ? null : LevelRules.hint(why());
		return hint == null ? ErrorCode.NOT_LEVELED.hint() : hint;
	}

	/** The next step after a stop that concerns everything that is left, or null after any other. */
	private static String whole(Stop stop) {
		if (stop == Stop.TIME_UP) return LevelRules.again();
		if (stop == Stop.NO_BLOCKS) return LevelRules.getBlocks();
		return stop == Stop.INVENTORY_FULL ? LevelRules.makeRoom() : null;
	}

	/** What keeps the first of them there for which there is something to say, or null. */
	private String why() {
		return left.stream().map(BlockLines.Block::why).filter(Objects::nonNull).findFirst().orElse(null);
	}

	/** The error when nothing was done at all, with what kept the first one there. */
	private ToolResult nothing(Stop stop, String pos) {
		String kept = whole(stop) == null ? why() : null;
		String why = kept != null ? kept : stop == null ? "none of them was reached" : stop.reason();
		return ToolResult.error(ErrorCode.NOT_LEVELED, "nothing was dug or placed, and " + left.size() + (left.size() == 1 ? " block is" : " blocks are") + " left: " + why
			+ "; you are at " + pos + BlockLines.helpers(helpers), next(stop));
	}

	/** The error with what was done before it. */
	public ToolResult addTo(ToolResult error) {
		return error.adding("; so far dug=" + dug + " placed=" + placed + " left=" + left.size() + BlockLines.helpers(helpers));
	}
}
