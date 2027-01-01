package wayfarer.core.placing;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The block that the AI asks for, and if it matters, how it has to stand: as in commands, {@code oak_stairs[facing=east,half=top]}.
 *
 * @param id    the id as an item, or that of one of the blocks that an item places, such as {@code oak_wall_sign}, without {@code minecraft:}
 * @param state the properties that matter, with their values
 */
public record WantedBlock(String id, Map<String, String> state) {
	private static final String VANILLA = "minecraft:";
	private static final Pattern TEXT = Pattern.compile("(?:" + VANILLA + ")?([^\\[\\]]+)(?:\\[([^\\[\\]]*)])?");
	private static final Pattern PROPERTY = Pattern.compile("(\\w+)=(\\w+)");

	/** The block that {@code text} asks for, or null if it is not written like the example above. */
	public static WantedBlock parse(String text) {
		Matcher parts = TEXT.matcher(text);
		if (!parts.matches()) return null;
		Map<String, String> state = new LinkedHashMap<>();
		if (parts.group(2) != null) {
			for (String part : parts.group(2).toLowerCase(Locale.ROOT).replace(" ", "").split(",")) {
				Matcher property = PROPERTY.matcher(part);
				if (!property.matches()) return null;
				state.put(property.group(1), property.group(2));
			}
		}
		return new WantedBlock(parts.group(1).strip(), Collections.unmodifiableMap(state));
	}

	/** Whether a block that stands like this is what the AI wants. */
	public boolean matches(Map<String, String> placed) {
		return placed.entrySet().containsAll(state.entrySet());
	}

	/** What the AI is told about a block that stands like this: {@code id}, and what it wanted to choose. */
	public String describe(String id, Map<String, String> placed) {
		String chosen = chosen(placed);
		return chosen.isEmpty() ? id : id + "[" + chosen + "]";
	}

	/**
	 * Why something the AI wants to choose does not exist, or null if it does.
	 *
	 * @param known the names of all properties that the block can have, wherever it is
	 */
	public String unknown(List<String> known) {
		for (String name : state.keySet()) {
			if (!known.contains(name)) return id + " has no " + name + (known.isEmpty() ? "" : "; it has " + String.join(", ", known));
		}
		return null;
	}

	/** What the AI can choose among instead, when nothing {@code possible} is what it wants. */
	public String instead(List<Map<String, String>> possible) {
		String choice = possible.stream().map(this::chosen).filter(chosen -> !chosen.isEmpty()).distinct().collect(Collectors.joining(" or "));
		return "from where you stand, " + id + (choice.isEmpty() ? " gets no " + String.join(" or ", state.keySet()) : " can only get " + choice);
	}

	/** What the AI is told when it has named one of the blocks that an item places, and the item only becomes another one of them there. */
	public String becomes(List<String> others) {
		return "from where you stand, " + id + " would become " + String.join(" or ", others);
	}

	private String chosen(Map<String, String> placed) {
		return state.keySet().stream().filter(placed::containsKey).map(name -> name + "=" + placed.get(name)).collect(Collectors.joining(","));
	}
}
