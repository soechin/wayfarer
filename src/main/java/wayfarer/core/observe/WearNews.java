package wayfarer.core.observe;

import wayfarer.core.observe.ItemList.Item;
import wayfarer.core.observe.ItemList.Place;
import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the player wears or holds that is wearing out, so that the AI can change or repair it in time. It is told at each {@link Durability#step step}
 * on the way down. The client thread says what the player uses, and the MCP threads take the news when they answer.
 *
 * <p>Items are told apart by their id only. Cost: when the player changes back and forth between two of the same item, the one with
 * fewer uses is told each time.
 */
public final class WearNews implements News {
	/** @param max how often a new one can be used; that of what does not wear out does not matter */
	public record Used(Item item, int max) {
		private int step() {
			return Durability.step(item.uses(), max);
		}
	}

	private List<Used> now = List.of();
	/** By the id of the item, the step that the AI knows of, or a higher one if there have been more uses since, as after a repair. */
	private final Map<String, Integer> known = new HashMap<>();

	/** @param now what the player wears and holds; what does not wear out does not matter */
	public synchronized void see(List<Used> now) {
		this.now = now.stream().filter(used -> used.item().uses() != null).toList();
		for (Used used : this.now) known.computeIfPresent(used.item().id(), (_, step) -> Math.max(step, used.step()));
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
		for (Used used : now) {
			Item item = used.item();
			int step = used.step();
			Integer before = known.put(item.id(), step);
			if (step == Durability.PLENTY || before != null && before <= step) continue;
			lines.add(Kv.of("wearing_out").put("item", item.id()).put("uses", item.uses())
				.put("in_hand", item.place() == Place.IN_HAND ? true : null)
				.put("offhand", item.place() == Place.OFFHAND ? true : null)
				.put("worn", item.place() == Place.WORN ? true : null).quote("hint", "before uses= is 0, repair it with anvil or get another one").toString());
		}
		return lines;
	}
}
