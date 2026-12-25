package wayfarer.core.attacking;

import wayfarer.core.breaking.Drops;
import wayfarer.core.breaking.Drops.Item;
import wayfarer.core.result.Kv;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * What the mobs of a fight have dropped, by comparing the items that lie around with those from before it. Unlike with a block, the player moves about
 * meanwhile and picks up some of it, so it tells only what still lies there. Cost: what something else drops during the fight is told as well.
 */
public final class Loot {
	/** How many there were of each item in the world, by its number. */
	private final Map<Integer, Integer> before;

	/** @param items all that are known when the fight begins */
	public Loot(List<Item> items) {
		before = items.stream().collect(Collectors.toMap(Item::entity, Item::count));
	}

	/**
	 * Whether to wait for more of it, or until it lies.
	 *
	 * @param items those that are there now
	 * @param since how many game ticks ago the last mob has died. Vanilla: it drops its loot in that very tick ({@code LivingEntity.die}).
	 */
	public boolean isComing(List<Item> items, long since) {
		return since <= Drops.NOTHING_TICKS || since <= Drops.MAX_TICKS && items.stream().anyMatch(item -> added(item) > 0 && !item.lies());
	}

	/** How many of the item have come since the fight began. Vanilla puts items of a kind that lie together into one. */
	private int added(Item item) {
		return item.count() - before.getOrDefault(item.entity(), 0);
	}

	private Map<String, List<Item>> kinds(List<Item> items) {
		return items.stream().filter(item -> added(item) > 0).collect(Collectors.groupingBy(Item::kind, LinkedHashMap::new, Collectors.toList()));
	}

	/** One line per kind, as for a block. */
	public List<String> lines(List<Item> items) {
		return kinds(items).entrySet().stream()
			.map(kind -> Drops.line(kind.getKey(), kind.getValue().stream().mapToInt(this::added).sum(), kind.getValue())).toList();
	}

	/** The same in short, at the end of a line: only the kinds, and the places of all of them together. */
	public Kv addTo(Kv line, List<Item> items) {
		Map<String, List<Item>> kinds = kinds(items);
		if (kinds.isEmpty()) return line;
		return Drops.places(line.put("drops", String.join(",", kinds.keySet())), kinds.values().stream().flatMap(List::stream).toList());
	}
}
