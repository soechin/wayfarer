package wayfarer.core.building;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** What the AI is told of the blocks that go by where the player looks when it has not said which way they are to stand. */
public final class Directions {
	/**
	 * One kind of block.
	 *
	 * @param property what says it, such as {@code facing}
	 * @param values   what that can be
	 * @param usual    what it is in a line of {@code inspect_area} that does not say it
	 */
	public record Block(String id, String property, List<String> values, String usual) {
	}

	/** Some of them for which the same is to be said. */
	private record Same(String property, String meaning, List<String> values, String usual) {
	}

	/** Vanilla ({@code getStateForPlacement} and {@code getShape} of each kind): what {@code facing} means, by how the id ends. The first one counts. */
	private static final Map<String, String> MEANINGS = new LinkedHashMap<>();

	static {
		MEANINGS.put("stairs", "the way up");
		MEANINGS.put("trapdoor", "the side away from its hinge");
		MEANINGS.put("door", "the way one looks who walks in from outside");
		MEANINGS.put("bed", "the way from its foot to its head");
		MEANINGS.put("gate", "a way through it");
		MEANINGS.put("hopper", "the side to which it hands things on");
		MEANINGS.put("repeater", "the side from which the signal comes");
		MEANINGS.put("comparator", "the side from which the signal comes");
	}

	private static final String OTHERWISE = "the side on which its front or its tip is";

	private Directions() {
	}

	/** Why these are not placed, or null when there are none. */
	public static ToolResult refusal(Collection<Block> blocks) {
		if (blocks.isEmpty()) return null;
		Block first = blocks.iterator().next();
		Map<Same, List<String>> same = blocks.stream().collect(Collectors.groupingBy(block -> new Same(block.property(), meaning(block), block.values(), block.usual()),
			LinkedHashMap::new, Collectors.mapping(Block::id, Collectors.toList())));
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "the design does not say which way these are to stand: "
			+ blocks.stream().map(block -> block.id() + "[" + block.property() + "=]").collect(Collectors.joining(", ")),
			"write that in brackets behind each id, such as " + first.id() + "[" + first.property() + "=" + first.values().getLast() + "]. "
				+ same.entrySet().stream().map(kinds -> text(kinds.getKey(), kinds.getValue())).collect(Collectors.joining(". ")));
	}

	private static String meaning(Block block) {
		return switch (block.property()) {
			case "rotation" -> "the side from which one reads or sees it, 0 for south, 4 for west, 8 for north, 12 for east and the numbers in between for what is in between";
			case "orientation" -> "first the side on which its front is, then the one on which its top is";
			default -> MEANINGS.entrySet().stream().filter(kind -> block.id().endsWith(kind.getKey())).map(Map.Entry::getValue).findFirst().orElse(OTHERWISE);
		};
	}

	private static String text(Same same, List<String> ids) {
		String values = same.property().equals("rotation") ? "" : ": " + String.join(", ", same.values());
		return same.property() + "= of " + String.join(", ", ids) + " is " + same.meaning() + values + "; a line of inspect_area without it means " + same.usual();
	}
}
