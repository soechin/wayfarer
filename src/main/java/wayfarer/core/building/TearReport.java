package wayfarer.core.building;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;

/**
 * What the AI is told when a call of {@code tear_down} is over.
 *
 * @param broke   how many of the named blocks the call has taken away
 * @param left    those that still stand
 * @param helpers helper blocks that are still there
 */
public record TearReport(int broke, List<BlockLines.Block> left, List<BlockLines.Block> helpers) {
	/**
	 * What else there is to say.
	 *
	 * @param pos   where the player is
	 * @param got   a line for each kind of item that has come into the inventory
	 * @param lying a line for each kind of item that still lies there
	 */
	public record Scene(String pos, List<String> got, List<String> lying) {
	}

	/** Takes the reasons in the order in which their next steps count. */
	public TearReport {
		left = left.stream().sorted(Comparator.comparingInt(TearRules::rank)).toList();
	}

	/** @param stop why no further block was begun, or null if there was nothing more to do */
	public ToolResult told(Stop stop, Scene scene) {
		Rest rest = new Rest(left, stop, ErrorCode.NOT_TORN_DOWN, TearRules.whole(stop), TearRules::hint);
		if (broke == 0 && !left.isEmpty()) return rest.nothing("nothing was taken down", scene.pos(), helpers);
		Kv first = Kv.of("OK").put("broke", broke).put("none_there", broke == 0 ? true : null).put("left", rest.count()).put("stopped", rest.stopped())
			.put("pos", scene.pos()).quote("hint", rest.next());
		return ToolResult.ok(first + BlockLines.section("got", scene.got()) + BlockLines.section("left", BlockLines.of(left)) + BlockLines.section("drops", scene.lying())
			+ BlockLines.section("helper_blocks", BlockLines.of(helpers)));
	}

	/** The error with what was done before it. */
	public ToolResult addTo(ToolResult error) {
		return error.adding("; so far broke=" + broke + " left=" + left.size() + BlockLines.helpers(helpers));
	}
}
