package wayfarer.core.items;

import wayfarer.core.observe.ItemList;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** The items that have come to the player during one call, such as what they caught, and what became of each. */
public final class Arrivals {
	private final List<ItemList.Item> carried = new ArrayList<>();
	/** The lines of what the player does not have, or not yet. */
	private final List<String> others = new ArrayList<>();
	private int count;

	/** Forgets them, to tell of all of them anew: what lay somewhere can be in the inventory by now. */
	public void clear() {
		carried.clear();
		others.clear();
		count = 0;
	}

	/** One that is in the inventory. */
	public void carried(ItemList.Item item) {
		add(item, item.count(), "");
	}

	/**
	 * One that did not get to the player and is at {@code pos}.
	 *
	 * @param got how many of it are in the inventory all the same, when that had room for only some, here as in the next ones
	 */
	public void lies(ItemList.Item item, int got, String pos) {
		add(item, got, " pos=" + pos);
	}

	/** One that the call has no time to follow: it flies to the player, or the server has not told yet that they have it. */
	public void coming(ItemList.Item item, int got) {
		add(item, got, " coming=true");
	}

	/** One that is gone, as in lava, and not in the inventory. */
	public void lost(ItemList.Item item, int got) {
		add(item, got, " lost=true");
	}

	private void add(ItemList.Item item, int got, String rest) {
		count++;
		if (got > 0) carried.add(item.of(got));
		if (got < item.count()) others.add(ItemList.lines(List.of(item.of(item.count() - got))).getFirst() + rest);
	}

	/** How many there are. Several of an item that came together, such as 10 ink_sac, are one. */
	public int count() {
		return count;
	}

	/** One line per kind that the player has got, and one for each that they have not, or not all of. */
	public List<String> lines() {
		return Stream.concat(ItemList.lines(carried).stream(), others.stream()).toList();
	}
}
