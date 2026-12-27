package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * What was in the places of a design when the game last knew them, because it knows only what is near the player. Whoever builds still knows what they have
 * put up at the far end. Without that, a design that is wider than they can see is never finished: from each end, the other one seems not to be there.
 *
 * <p>Design choice: what somebody changes there meanwhile is noticed only when the player is near it again. Cost: a building can count as finished
 * although a block is gone that was there before.
 *
 * @param <T> what there can be in a place
 */
public final class LastSeen<T> {
	private final Map<Pos, T> seen = new HashMap<>();

	/** Forgets all other places. */
	public void keep(Set<Pos> places) {
		seen.keySet().retainAll(places);
	}

	/**
	 * What is in that place as far as is known, or null when it was never seen.
	 *
	 * @param now what the game knows to be there now, or null when that is too far away
	 */
	public T at(Pos place, T now) {
		if (now == null) return seen.get(place);
		seen.put(place, now);
		return now;
	}
}
