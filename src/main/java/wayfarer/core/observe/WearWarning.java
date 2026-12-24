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
	 * @param now   what the player wears and holds; what does not wear out does not matter
	 * @param shown whether the player would see it now; otherwise it is told as soon as they would
	 */
	public String see(List<Item> now, boolean shown) {
		String warning = null;
		for (Item item : now) {
			if (item.uses() == null) continue;
			if (item.uses() > Durability.LAST_USES) told.remove(item.id());
			else if (shown && told.add(item.id())) warning = item.id() + " is about to break (uses left: " + item.uses() + ")";
		}
		return warning;
	}

	/** The player has left the world; in the next one they have other things. */
	public void forget() {
		told.clear();
	}
}
