package wayfarer.core.observe;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** The kinds of blocks that the AI looks for, as a list of ids. */
public final class BlockIds {
	/** Design choice: enough for four ores, each in stone and in deepslate. Cost: for more kinds the AI has to call again. */
	public static final int MAX = 8;

	/**
	 * What the game knows of an id.
	 *
	 * @param known whether there is a block with it
	 * @param air   whether that is air, which vanilla has several kinds of
	 */
	public record Asked(String id, boolean known, boolean air) {
	}

	private BlockIds() {
	}

	/** Reads a text such as {@code iron_ore, minecraft:deepslate_iron_ore}: the ids without {@code minecraft:}, each of them once. */
	public static List<String> parse(String text) {
		return Arrays.stream(text.split(",")).map(id -> id.strip().replaceFirst("^minecraft:", "")).filter(id -> !id.isEmpty()).distinct().toList();
	}

	/** Why the AI cannot look for these, or null if it can. One wrong id is enough, so that it is not taken for a block that is not there. */
	public static ToolResult refusal(List<Asked> asked) {
		if (asked.isEmpty()) return refused("no block is named", "give ids such as iron_ore,deepslate_iron_ore");
		if (asked.size() > MAX) return refused("these are " + asked.size() + " kinds of blocks", "name at most " + MAX + " in one call, and the others in the next");
		String unknown = asked.stream().filter(block -> !block.known()).map(Asked::id).collect(Collectors.joining(", "));
		if (!unknown.isEmpty()) {
			return refused("there is no block " + unknown, "write the id of the block, which can differ from that of its item, such as wheat for wheat_seeds");
		}
		return asked.stream().anyMatch(Asked::air) ? refused("air is almost everywhere", "leave it out; to see which places are air, call inspect_area") : null;
	}

	private static ToolResult refused(String reason, String hint) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, hint);
	}
}
