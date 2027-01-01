package wayfarer.core.attacking;

import wayfarer.core.nav.Stride.At;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Whether somebody gets nearer to something: a mob to the player, or the player to where they want to be. Whoever goes back and forth does not, because only what
 * is nearer than all places before counts. Neither does one who stands while the other comes, because all of them are compared by where the other is now.
 */
public final class Approach {
	/** For one who has to get on: whatever they went back does not count when they make up for it, however long ago it was. */
	public static final int EVER = Integer.MAX_VALUE;

	private final int memory;
	/** Where they were since they were the nearest, the oldest first. */
	private final Deque<At> places = new ArrayDeque<>();
	private int still;

	/** @param memory how many ticks before count, so that one who has gone away and comes back after that does come */
	public Approach(int memory) {
		this.memory = memory;
	}

	/**
	 * To be called in every tick; answers whether they are nearer now, as at the beginning.
	 *
	 * @param anew whether only what comes after this counts from now on, because a hit still throws them, or they want to be somewhere else than before
	 */
	public boolean comes(At now, At to, boolean anew) {
		double far = now.distance(to.x(), to.z());
		boolean comes = places.stream().allMatch(place -> far < place.distance(to.x(), to.z()));
		if (comes) still = 0;
		else if (!anew) still++;
		if (comes || anew) places.clear();
		places.add(now);
		if (places.size() > memory) places.remove();
		return comes;
	}

	/** For how many ticks they have not come. Those that began anew do not count: where a hit throws somebody does not tell where they want to go. */
	public int still() {
		return still;
	}
}
