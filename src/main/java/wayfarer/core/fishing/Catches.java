package wayfarer.core.fishing;

import wayfarer.core.observe.ItemList;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** What one call has caught so far. */
public final class Catches {
	private final List<ItemList.Item> carried = new ArrayList<>();
	/** The lines of those that the player does not have, or not yet. */
	private final List<String> others = new ArrayList<>();
	private boolean treasure = true;

	/** Whether there can be treasure where the next ones come from. */
	public void treasure(boolean possible) {
		treasure = possible;
	}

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

	/** How many there are. A catch of several of an item, such as 10 ink_sac, is one. */
	public int count() {
		return carried.size() + others.size();
	}

	/** One line per kind that the player has got, and one for each of the others. */
	private List<String> lines() {
		return Stream.concat(ItemList.lines(carried).stream(), others.stream()).toList();
	}

	/**
	 * The reply when the player has fished as long as they could.
	 *
	 * @param uses    how often the rod can still be used, or null if it does not wear out or there is none any more
	 * @param stopped why that was not until there were enough, or null
	 */
	ToolResult told(Integer uses, String stopped) {
		return ToolResult.ok(Section.of(Kv.of("OK").put("caught", count()).put("uses", uses).put("treasure", treasure ? null : false)
			.put("stopped", stopped), lines()));
	}

	/** The error with what was caught before it, if there is anything. */
	public ToolResult addTo(ToolResult error) {
		return count() == 0 ? error : error.adding("; caught so far: " + String.join(", ", lines()));
	}
}
