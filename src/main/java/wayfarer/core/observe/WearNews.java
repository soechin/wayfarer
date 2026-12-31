package wayfarer.core.observe;

import wayfarer.core.observe.ItemList.Item;
import wayfarer.core.observe.ItemList.Place;
import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the player wears or holds that is about to break, so that the AI can change or repair it in time. It is told again whenever
 * there are fewer uses left. The client thread says what the player uses, and the MCP threads take the news when they answer.
 *
 * <p>Items are told apart by their id only. Cost: when the player changes back and forth between two of the same item, the one with
 * fewer uses is told each time.
 */
public final class WearNews implements News {
	private List<Item> now = List.of();
	/** By the id of the item, the uses left that the AI knows of, or more if there have been more since, as after a repair. */
	private final Map<String, Integer> known = new HashMap<>();

	/** @param now what the player wears and holds; what does not wear out does not matter */
	public synchronized void see(List<Item> now) {
		this.now = now.stream().filter(item -> item.uses() != null).toList();
		for (Item item : this.now) known.computeIfPresent(item.id(), (_, uses) -> Math.max(uses, item.uses()));
	}

	/** The player has left the world; in the next one they have other things. */
	public synchronized void forget() {
		now = List.of();
		known.clear();
	}

	/** {@inheritDoc} Each says how many uses are left now. */
	@Override
	public synchronized List<String> take() {
		List<String> lines = new ArrayList<>();
		for (Item item : now) {
			Integer before = known.put(item.id(), item.uses());
			if (item.uses() > Durability.LAST_USES || before != null && before <= item.uses()) continue;
			lines.add(Kv.of("wearing_out").put("item", item.id()).put("uses", item.uses())
				.put("in_hand", item.place() == Place.IN_HAND ? true : null)
				.put("offhand", item.place() == Place.OFFHAND ? true : null)
				.put("worn", item.place() == Place.WORN ? true : null).quote("hint", "replace it, or repair it with anvil").toString());
		}
		return lines;
	}
}
