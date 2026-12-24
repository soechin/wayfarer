package wayfarer.core.using;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What the AI has named to use an item on: the place at a position, an animal, or nothing to throw it. What it has left out is null.
 *
 * @param animal its kind, such as {@code sheep}
 */
public record UseTarget(Integer x, Integer y, Integer z, String animal) {
	public UseTarget {
		animal = animal == null ? null : animal.replaceFirst("^minecraft:", "");
	}

	public boolean isNothing() {
		return x == null && y == null && z == null && animal == null;
	}

	/** Whether it is a whole position and nothing else. */
	public boolean isPlace() {
		return x != null && y != null && z != null && animal == null;
	}

	/**
	 * Why this is not one target that the item takes, or null. The hint says what it takes.
	 *
	 * @param onPlaces whether the item is for a place
	 * @param kinds    the kinds of animals it is for
	 * @param tool     the tool that does something else with the item, or null
	 */
	public ToolResult refusal(String item, boolean onPlaces, List<String> kinds, String tool) {
		String wrong = wrong(item, onPlaces, kinds);
		if (wrong == null) return null;
		String animals = kinds.isEmpty() ? null : "entity: " + String.join(", ", kinds);
		String place = onPlaces ? "x, y and z of the place that is to change" : null;
		String nothing = UseRules.isThrown(item) ? "none of them to throw it" : null;
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, wrong, "give " + Stream.of(place, animals, nothing).flatMap(Stream::ofNullable)
			.collect(Collectors.joining(", or ")) + (tool == null ? "" : "; or call " + tool + " for it"));
	}

	private String wrong(String item, boolean onPlaces, List<String> kinds) {
		List<String> missing = Stream.of(x == null ? "x" : null, y == null ? "y" : null, z == null ? "z" : null).flatMap(Stream::ofNullable).toList();
		boolean position = missing.size() < 3;
		if (isNothing()) return UseRules.isThrown(item) ? null : "nothing is named to use " + item + " on";
		if (animal != null && position) return "both a position and an entity are named, but " + item + " is used on one thing";
		if (animal != null) return kinds.contains(animal) ? null : item + " is not used on " + animal;
		if (!onPlaces) return item + " is used on an animal, and not on a position";
		return missing.isEmpty() ? null : "the position is incomplete, without " + String.join(" and ", missing);
	}
}
