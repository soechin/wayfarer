package wayfarer.core.items;

import wayfarer.core.observe.ItemList;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** The items that have come to the player during one call, such as what they caught, and what became of each. */
public final class Arrivals {
	private final List<ItemList.Item> carried = new ArrayList<>();
	/** The lines of those that the player does not have, or not yet. */
	private final List<String> others = new ArrayList<>();

	/** One that is in the inventory. */
	public void carried(ItemList.Item item) {
		carried.add(item);
	}

	/** One that did not get to the player and is at {@code pos}. */
	public void lies(ItemList.Item item, String pos) {
		others.add(line(item) + " pos=" + pos);
	}

	/** One that the call has no time to follow: it flies to the player, or the server has not told yet that they have it. */
	public void coming(ItemList.Item item) {
		others.add(line(item) + " coming=true");
	}

	/** One that is gone, as in lava, and not in the inventory. */
	public void lost(ItemList.Item item) {
		others.add(line(item) + " lost=true");
	}

	private static String line(ItemList.Item item) {
		return ItemList.lines(List.of(item)).getFirst();
	}

	/** How many there are. Several of an item that came together, such as 10 ink_sac, are one. */
	public int count() {
		return carried.size() + others.size();
	}

	/** One line per kind that the player has got, and one for each of the others. */
	public List<String> lines() {
		return Stream.concat(ItemList.lines(carried).stream(), others.stream()).toList();
	}
}
