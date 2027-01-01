package wayfarer.core.observe;

import wayfarer.core.result.Kv;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lists items, one line per kind, in the order they are given. Stacks of a kind are counted together, but not with those that wore out more
 * or less or have other details.
 */
public final class ItemList {
	/** @param uses how often it can still be used before it breaks, or null if it does not wear out */
	public record Item(String id, int count, Integer uses, ItemDetails details) {
		/** One of which the id is all that matters. */
		public Item(String id, int count, Integer uses) {
			this(id, count, uses, ItemDetails.NONE);
		}

		/** The same with another number of them. */
		public Item of(int count) {
			return new Item(id, count, uses, details);
		}

		public Item with(ItemDetails details) {
			return new Item(id, count, uses, details);
		}
	}

	private ItemList() {
	}

	public static List<String> lines(List<Item> items) {
		Map<Item, Integer> kinds = new LinkedHashMap<>();
		for (Item item : items) kinds.merge(item.of(1), item.count(), Integer::sum);
		return kinds.entrySet().stream().map(kind -> line(kind.getKey().of(kind.getValue()))).toList();
	}

	static String line(Item item) {
		return item.details().addTo(Kv.of(item.id()).put("n", item.count() > 1 ? item.count() : null).put("uses", item.uses())).toString();
	}
}
