package wayfarer.core.observe;

import wayfarer.core.result.ForeignText;
import wayfarer.core.result.Kv;

import java.util.List;

/**
 * What an item is beyond its id.
 *
 * @param kind         which potion it holds, such as {@code healing}, or null
 * @param enchantments with their levels, such as {@code sharpness:5}, in the order in which they are told
 * @param name         what somebody has called it, or null. It is their text, so it is kept as one word only
 */
public record ItemDetails(String kind, List<String> enchantments, String name) {
	static final ItemDetails NONE = new ItemDetails(null, List.of(), null);

	public ItemDetails {
		if (name != null) name = ForeignText.word(name);
	}

	/** Adds what there is of it to a line about the item. */
	public Kv addTo(Kv line) {
		return line.put("kind", kind).put("enchantments", enchantments.isEmpty() ? null : String.join(",", enchantments)).put("name", name);
	}
}
