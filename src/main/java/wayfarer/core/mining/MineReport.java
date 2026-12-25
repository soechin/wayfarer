package wayfarer.core.mining;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.observe.NearbyList;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * What the AI is told of the blocks of a vein or a tree when a call is over.
 *
 * @param all  how many blocks there were at first
 * @param left those that are still there
 */
public record MineReport(Lode lode, int all, List<Left> left) {
	/** @param why what keeps it there, or null if it was not its turn yet */
	public record Left(Pos pos, String why) {
	}

	/**
	 * What else there is to say.
	 *
	 * @param pos     where the player is
	 * @param torches how many the player has put up, or null for none
	 * @param got     a line for each kind of item that has come into the inventory
	 * @param lying   a line for each kind of item that still lies there
	 */
	public record Scene(String pos, Integer torches, List<String> got, List<String> lying) {
	}

	private int mined() {
		return all - left.size();
	}

	/** @param stop why no further block was begun, or null if there was nothing more to do */
	public ToolResult told(Stop stop, Scene scene) {
		if (mined() == 0) return nothing(stop, scene.pos());
		StringBuilder text = new StringBuilder(Kv.of("OK").put("mined", lode.name()).put("n", mined()).put("left", left.isEmpty() ? null : left.size())
			.put("stopped", left.isEmpty() || stop == null ? null : stop.word()).put("pos", scene.pos()).put("torches", scene.torches()).toString());
		text.append('\n').append(Section.of(Kv.of("got").put("none", scene.got().isEmpty() ? true : null), scene.got()));
		if (!left.isEmpty()) text.append('\n').append(Section.of(Kv.of("left"), leftLines()));
		if (!scene.lying().isEmpty()) text.append('\n').append(Section.of(Kv.of("drops"), scene.lying()));
		return ToolResult.ok(text.toString());
	}

	/** The error when not a single one was mined, with what kept the first one there. */
	private ToolResult nothing(Stop stop, String pos) {
		String why = left.stream().map(Left::why).filter(reason -> reason != null).findFirst().orElse(stop == null ? "it was not reached" : stop.reason());
		return ToolResult.error(ErrorCode.NOT_MINED, "could not mine any " + lode.name() + ": " + why + "; you are at " + pos);
	}

	/** The error with what was done before it. */
	public ToolResult addTo(ToolResult error) {
		return error.adding("; mined " + mined() + " of " + all + " " + lode.name() + " so far");
	}

	/** One line for all that are left for the same reason. */
	private List<String> leftLines() {
		Map<String, List<Left>> reasons = new LinkedHashMap<>();
		for (Left block : left) reasons.computeIfAbsent(block.why(), _ -> new ArrayList<>()).add(block);
		List<String> lines = new ArrayList<>();
		reasons.forEach((why, blocks) -> {
			List<String> places = blocks.stream().limit(NearbyList.MAX_EACH).map(block -> text(block.pos())).toList();
			lines.add(Kv.of(lode.name()).put("n", blocks.size() > 1 ? blocks.size() : null).put("pos", places.getFirst())
				.put("others", places.size() > 1 ? places.stream().skip(1).collect(Collectors.joining(";")) : null).quote("why", why).toString());
		});
		return lines;
	}

	private static String text(Pos p) {
		return Coords.block(p.x(), p.y(), p.z());
	}
}
