package wayfarer.core.shooting;

import java.util.HashMap;
import java.util.Map;

/** Counts the arrows that do nothing to what they are shot at, so that the player stops when it is in vain. */
public final class Misses<T> {
	/**
	 * Design choice: arrows stray and mobs move, but so many in a row miss only what cannot be hit from here. Cost: that many arrows, and 6 seconds in which the
	 * player stands still.
	 */
	public static final int MOST = 5;

	/** How many arrows have been shot at each since it was hurt last. */
	private final Map<T, Integer> since = new HashMap<>();

	public void shot(T at) {
		since.merge(at, 1, Integer::sum);
	}

	public void hurt(T mob) {
		since.remove(mob);
	}

	/** Whether to shoot no more at it. */
	public boolean isInVain(T at) {
		return since.getOrDefault(at, 0) >= MOST;
	}
}
