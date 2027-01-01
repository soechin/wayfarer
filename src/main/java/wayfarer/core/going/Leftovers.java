package wayfarer.core.going;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Collectors;

/**
 * What a player has changed to get on and has not put right again.
 *
 * @param open   the doors that they have opened and that are still open
 * @param blocks those that they have placed to get up a wall and that are still there
 */
public record Leftovers(List<Door> open, List<Pos> blocks) {
	/** Where these doors are, or null without any. */
	static String texts(List<Door> doors) {
		return doors.isEmpty() ? null : doors.stream().map(Door::text).collect(Collectors.joining(";"));
	}

	/** These doors with what to say of them, or nothing without any. */
	static String names(String what, List<Door> doors) {
		return doors.isEmpty() ? "" : what + doors.stream().map(Door::name).collect(Collectors.joining(", "));
	}

	String openTexts() {
		return texts(open);
	}

	String blockTexts() {
		return blocks.isEmpty() ? null : blocks(";");
	}

	String openNames() {
		return names("; left open: ", open);
	}

	String blockNames() {
		return blocks.isEmpty() ? "" : "; blocks that you placed to climb and that are still there: " + blocks(", ");
	}

	private String blocks(String between) {
		return blocks.stream().map(block -> Coords.block(block.x(), block.y(), block.z())).collect(Collectors.joining(between));
	}

	/** A reply that tells of them as well, in its first line when it has several. */
	public ToolResult addedTo(ToolResult reply) {
		if (!reply.ok()) return reply.adding(openNames()).adding(blockNames());
		int end = reply.text().indexOf('\n');
		String first = end < 0 ? reply.text() : reply.text().substring(0, end);
		return ToolResult.ok(Kv.of(first).put("left_open", openTexts()).put("left_blocks", blockTexts()) + reply.text().substring(first.length()));
	}
}
