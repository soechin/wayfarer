package wayfarer.core.attacking;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * When each mob has struck last, as far as the player sees that.
 *
 * @param <M> what stands for a mob
 */
public final class SeenBlows<M> {
	/** In game time. */
	private final Map<M, Long> last = new HashMap<>();
	private Set<M> swinging = Set.of();
	private Set<M> rearing = Set.of();

	/**
	 * Takes note of which mobs strike; to be called in every tick.
	 *
	 * @param swinging those that swing an arm, which begins with a blow
	 * @param rearing  those that stand on their hind legs, which ends with a blow
	 * @param now      the game time
	 */
	public void watch(Set<M> swinging, Set<M> rearing, long now) {
		swinging.stream().filter(mob -> !this.swinging.contains(mob)).forEach(mob -> last.put(mob, now));
		this.rearing.stream().filter(mob -> !rearing.contains(mob)).forEach(mob -> last.put(mob, now));
		this.swinging = swinging;
		this.rearing = rearing;
	}

	/**
	 * For how many ticks from now on the mob cannot strike.
	 *
	 * @param rest how long it cannot after a blow
	 */
	public int quiet(M mob, int rest, long now) {
		return last.containsKey(mob) ? (int) Math.max(0, last.get(mob) + rest - now) : 0;
	}
}
