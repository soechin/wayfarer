package wayfarer.core.observe;

import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lists the items a player carries, one line per kind, in the order they are given. Stacks of a kind are counted together, but
 * not with worn items and those in the off hand, which are of no use to a tool that takes items from the inventory, nor with
 * those that wore out more or less or have other details.
 */
public final class ItemList {
	/** Where the player carries an item. */
	public enum Place {
		INVENTORY, IN_HAND, OFFHAND, WORN
	}

	/** @param uses how often it can still be used before it breaks, or null if it does not wear out */
	public record Item(String id, int count, Integer uses, Place place, ItemDetails details) {
		/** One of which the id is all that matters. */
		public Item(String id, int count, Integer uses, Place place) {
			this(id, count, uses, place, ItemDetails.NONE);
		}

		/** The same with another number of them. */
		public Item of(int count) {
			return new Item(id, count, uses, place, details);
		}

		public Item with(ItemDetails details) {
			return new Item(id, count, uses, place, details);
		}
	}

	private record Kind(String id, Integer uses, Place place, ItemDetails details) {
		/** What is in hand is a part of the inventory. */
		static Kind of(Item item) {
			return new Kind(item.id(), item.uses(), item.place() == Place.IN_HAND ? Place.INVENTORY : item.place(), item.details());
		}
	}

	private ItemList() {
	}

	public static List<String> lines(List<Item> items) {
		Map<Kind, List<Item>> kinds = new LinkedHashMap<>();
		for (Item item : items) kinds.computeIfAbsent(Kind.of(item), _ -> new ArrayList<>()).add(item);
		List<String> lines = new ArrayList<>();
		kinds.forEach((kind, same) -> {
			int n = same.stream().mapToInt(Item::count).sum();
			lines.add(kind.details().addTo(Kv.of(kind.id()).put("n", n > 1 ? n : null).put("uses", kind.uses()))
				.put("in_hand", same.stream().anyMatch(item -> item.place() == Place.IN_HAND) ? true : null)
				.put("offhand", kind.place() == Place.OFFHAND ? true : null)
				.put("worn", kind.place() == Place.WORN ? true : null).toString());
		});
		return lines;
	}
}
