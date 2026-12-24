package wayfarer.core.fishing;

import wayfarer.core.observe.ItemList.Item;

import java.util.List;
import java.util.stream.IntStream;

/**
 * What has come into an inventory, from what was in each of its slots before and is there now. An empty slot has an item of which there are 0.
 * Cost: what the player picks up or puts there at the same time counts, too.
 */
public final class Gain {
	private Gain() {
	}

	/** How many more there are of the item with this id. */
	public static int of(String id, List<Item> before, List<Item> now) {
		return count(id, now) - count(id, before);
	}

	private static int count(String id, List<Item> items) {
		return items.stream().filter(item -> item.id().equals(id)).mapToInt(Item::count).sum();
	}

	/** The first item of which there is more, as it is in the slot that it came into, and how many more; null if there is none. */
	public static Item first(List<Item> before, List<Item> now) {
		return IntStream.range(0, now.size()).filter(slot -> grew(before.get(slot), now.get(slot))).mapToObj(now::get)
			.filter(item -> of(item.id(), before, now) > 0).findFirst()
			.map(item -> new Item(item.id(), of(item.id(), before, now), item.uses(), item.place(), item.details())).orElse(null);
	}

	private static boolean grew(Item before, Item now) {
		return now.count() > (now.id().equals(before.id()) ? before.count() : 0);
	}
}
