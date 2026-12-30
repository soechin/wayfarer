package wayfarer.core.building;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.AreaList;
import wayfarer.core.observe.Box;
import wayfarer.core.observe.NearbyList;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tells where blocks are, in the form of {@code inspect_area}: one line for all of a kind that are there for the same reason. */
public final class BlockLines {
	/**
	 * One of the blocks.
	 *
	 * @param kind the id, and in brackets what matters of how it stands
	 * @param why  what keeps it there, or null if there is nothing to say
	 */
	public record Block(Pos pos, String kind, String why) {
	}

	private record Line(String kind, String why) {
	}

	private BlockLines() {
	}

	/** Of a line with many places only the first boxes are told, from the bottom up, as many as other tools tell of a kind. */
	public static List<String> of(List<Block> blocks) {
		Map<Line, List<Pos>> lines = new LinkedHashMap<>();
		for (Block block : blocks) lines.computeIfAbsent(new Line(block.kind(), block.why()), _ -> new ArrayList<>()).add(block.pos());
		return lines.entrySet().stream().map(line -> text(line.getKey(), line.getValue())).toList();
	}

	private static String text(Line line, List<Pos> places) {
		List<Box> boxes = AreaList.joined(places);
		List<Box> told = boxes.stream().limit(NearbyList.MAX_EACH).toList();
		return Kv.of(line.kind()).put("n", places.size() > 1 ? places.size() : null).put("at", Box.text(told))
			.put("cut", told.size() < boxes.size() ? true : null).quote("why", line.why()).toString();
	}

	/** Lines of a reply after those before, below a line with a name; nothing when there are none. */
	public static String section(String name, List<String> lines) {
		return lines.isEmpty() ? "" : "\n" + Section.of(Kv.of(name), lines);
	}

	/** What an error has to say of helper blocks that are still there; nothing when there are none. */
	public static String helpers(List<Block> helpers) {
		return helpers.isEmpty() ? "" : "; helper_blocks that are still there: " + String.join(", ", of(helpers));
	}
}
