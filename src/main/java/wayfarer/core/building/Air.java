package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Whether air leads from a place to where the player can have their eyes. When it does not, as in a closed room, nobody sees the place from there, and that
 * takes much less time to find out than to look at it from each of these places.
 */
public final class Air {
	/**
	 * Design choice: how much air to look at around a place. Enough for a hall of 20 by 20 that is 25 blocks high. Cost: in a larger one it counts as if there
	 * were a way out, so that each place is looked at from everywhere.
	 */
	static final int MOST = 10_000;

	private final BiPredicate<Pos, Pos> shut;
	private final Predicate<Pos> eyes;
	private final Map<Pos, Boolean> known = new HashMap<>();

	/**
	 * @param shut whether the block in the first place fills the whole side toward the second one, so that nobody sees through there, such as a closed door
	 * @param eyes whether the player can have their eyes there
	 */
	public Air(BiPredicate<Pos, Pos> shut, Predicate<Pos> eyes) {
		this.shut = shut;
		this.eyes = eyes;
	}

	/** Whether it does from there. */
	public boolean leadsFrom(Pos place) {
		Boolean before = known.get(place);
		if (before != null) return before;
		Set<Pos> room = new HashSet<>(Set.of(place));
		Deque<Pos> next = new ArrayDeque<>(room);
		boolean leads = false;
		while (!leads && !next.isEmpty()) {
			Pos at = next.remove();
			leads = eyes.test(at) || known.containsKey(at) || room.size() > MOST;
			for (Pos beside : Hold.around(at)) if (!shut.test(beside, at) && !shut.test(at, beside) && room.add(beside)) next.add(beside);
		}
		// Of a room without a way out all is known now, so that a place met here that is known already leads there.
		for (Pos at : room) known.put(at, leads);
		return leads;
	}
}
