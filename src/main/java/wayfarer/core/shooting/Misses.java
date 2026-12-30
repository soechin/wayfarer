package wayfarer.core.shooting;

import java.util.HashMap;
import java.util.Map;

/** Counts the arrows that do nothing to what they are shot at, so that the player stops when it is in vain. */
public final class Misses<T> {
	/**
	 * Design choice: simply a small number. Cost: that many arrows at a mob that nothing hurts, and the player leaves some that they could hit. Measured without
	 * a limit and without a delay of the network: arrows hurt phantoms 1393 times, and 66 of these times the player had shot more than 3 at them since the last.
	 */
	public static final int MOST = 3;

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
