package wayfarer.core.building;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;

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
		Rest rest = new Rest(left, stop, ErrorCode.NOT_LEVELED, whole(stop), LevelRules::hint);
		boolean nothing = dug + placed == 0;
		if (nothing && !left.isEmpty()) return rest.nothing("nothing was dug or placed", scene.pos(), helpers);
		Kv first = Kv.of("OK").put("dug", dug).put("placed", placed).put("with", with.isEmpty() ? null : String.join(",", with)).put("already_level", nothing ? true : null)
			.put("left", rest.count()).put("stopped", rest.stopped()).put("above", scene.above() > 0 ? scene.above() : null)
			.put("torches", scene.torches()).put("pos", scene.pos()).quote("hint", rest.next());
		return ToolResult.ok(first + BlockLines.section("got", scene.got()) + BlockLines.section("left", BlockLines.of(left)) + BlockLines.section("drops", scene.lying())
			+ BlockLines.section("helper_blocks", BlockLines.of(helpers)));
	}

	/** The next step after a stop that concerns everything that is left, or null after any other. */
	private static String whole(Stop stop) {
		if (stop != null && stop.isBreak()) return stop.next(LevelRules.again());
		if (stop == Stop.NO_BLOCKS) return LevelRules.getBlocks();
		return stop == Stop.INVENTORY_FULL ? LevelRules.makeRoom() : null;
	}

	/** The error with what was done before it. */
	public ToolResult addTo(ToolResult error) {
		return error.adding("; so far dug=" + dug + " placed=" + placed + " left=" + left.size() + BlockLines.helpers(helpers));
	}
}
