package wayfarer.core.observe;

import wayfarer.core.observe.ItemList.Item;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tells the player once when something they wear or hold is about to break. What the AI is told, and when, is up to {@link WearNews}. Items
 * are told apart by their id only, as there.
 */
public final class WearWarning {
	private final Set<String> told = new HashSet<>();

	/**
	 * What to tell now, or null.
	 *
	 * @param now what the player wears and holds; what does not wear out does not matter
	 */
	public String see(List<Item> now) {
		String warning = null;
		for (Item item : now) {
			if (item.uses() == null) continue;
			if (item.uses() > Durability.LAST_USES) told.remove(item.id());
			else if (told.add(item.id())) warning = item.id() + " is about to break (uses left: " + item.uses() + ")";
		}
		return warning;
	}
}
