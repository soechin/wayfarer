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
	private final Drops drops;

	/** @param items all that are known when the fight begins */
	public Loot(List<Item> items) {
		drops = new Drops(items);
	}

	/**
	 * Whether to wait for more of it, or until it lies.
	 *
	 * @param items those that are there now
	 * @param since how many game ticks ago the last mob has died. Vanilla: it drops its loot in that very tick ({@code LivingEntity.die}).
	 */
	public boolean isComing(List<Item> items, long since) {
		return since <= Drops.NOTHING_TICKS || since <= Drops.MAX_TICKS && items.stream().anyMatch(item -> drops.added(item) > 0 && !item.lies());
	}

	private Map<String, List<Item>> kinds(List<Item> items) {
		return items.stream().filter(item -> drops.added(item) > 0).collect(Collectors.groupingBy(Item::kind, LinkedHashMap::new, Collectors.toList()));
	}

	/** Adds it at the end of a line: only the kinds, and the places of all of them together. */
	public Kv addTo(Kv line, List<Item> items) {
		Map<String, List<Item>> kinds = kinds(items);
		if (kinds.isEmpty()) return line;
		return Drops.places(line.put("drops", String.join(",", kinds.keySet())), kinds.values().stream().flatMap(List::stream).toList());
	}
}
