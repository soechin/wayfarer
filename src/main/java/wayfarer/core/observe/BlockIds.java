package wayfarer.core.observe;

import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Collectors;

/** Which kinds of blocks the AI can look for. */
public final class BlockIds {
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

	/** Why the AI cannot look for these, or null if it can. One wrong id is enough, so that it is not taken for a block that is not there. */
	public static ToolResult refusal(List<Asked> asked) {
		ToolResult wrongNumber = KindIds.refusal(asked.size(), "block", "iron_ore,deepslate_iron_ore");
		if (wrongNumber != null) return wrongNumber;
		String unknown = asked.stream().filter(block -> !block.known()).map(Asked::id).collect(Collectors.joining(", "));
		if (!unknown.isEmpty()) {
			return KindIds.refused("there is no block " + unknown, "write the id of the block, which can differ from that of its item, such as wheat for wheat_seeds");
		}
		return asked.stream().anyMatch(Asked::air) ? KindIds.refused("air is almost everywhere", "leave it out; to see which places are air, call inspect_area") : null;
	}
}
