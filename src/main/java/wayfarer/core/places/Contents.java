package wayfarer.core.places;

import wayfarer.core.observe.ItemList;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;
import java.util.stream.Collectors;

/**
 * What was in a chest when its screen closed.
 *
 * @param free  how many of its slots were empty
 * @param items how many there were of each item, by its id, in the order of the slots
 */
public record Contents(int free, SequencedMap<String, Integer> items) {
	/** Counts the items together that are in several slots. Cost: how worn or enchanted something is, only a look into the chest tells. */
	public static Contents of(int free, List<ItemList.Item> slots) {
		SequencedMap<String, Integer> items = new LinkedHashMap<>();
		for (ItemList.Item slot : slots) items.merge(slot.id(), slot.count(), Integer::sum);
		return new Contents(free, items);
	}

	/** Whether there was one of these items in it. */
	boolean hasAny(List<String> wanted) {
		return wanted.stream().anyMatch(items::containsKey);
	}

	/** The same with only these items. */
	Contents only(List<String> wanted) {
		SequencedMap<String, Integer> some = new LinkedHashMap<>(items);
		some.keySet().retainAll(wanted);
		return new Contents(free, some);
	}

	/** Such as {@code cobblestone:80,torch:3}, or null when there was nothing in it. */
	String text() {
		return items.isEmpty() ? null : items.entrySet().stream().map(item -> item.getKey() + ":" + item.getValue()).collect(Collectors.joining(","));
	}
}
