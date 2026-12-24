package wayfarer.core.observe;

import wayfarer.core.result.ForeignText;
import wayfarer.core.result.Kv;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * What an item is beyond its id.
 *
 * @param kind         which potion it holds, such as {@code healing}, or null
 * @param enchantments their levels by their ids
 * @param name         what somebody has called it, or null. It is their text, so it is kept as one word only
 */
public record ItemDetails(String kind, Map<String, Integer> enchantments, String name) {
	static final ItemDetails NONE = new ItemDetails(null, Map.of(), null);

	public ItemDetails {
		if (name != null) name = ForeignText.word(name);
	}

	Kv addTo(Kv line) {
		String levels = enchantments.entrySet().stream().sorted(Map.Entry.comparingByKey())
			.map(enchantment -> enchantment.getKey() + ":" + enchantment.getValue()).collect(Collectors.joining(","));
		return line.put("kind", kind).put("enchantments", levels.isEmpty() ? null : levels).put("name", name);
	}
}
