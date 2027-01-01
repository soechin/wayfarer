package wayfarer.core.attacking;

/**
 * Keeps the player from waiting for a better moment forever. To wait is often better than to act at once, because a mob that has just struck does not
 * strike again soon. But what is foreseen is not exact, and it is made anew in each tick, so the better moment could stay ahead of them.
 */
public final class Patience {
	/** Vanilla: most mobs strike once in this time ({@code MeleeAttackGoal}), so whatever gap there is has come by then. */
	public static final int ROUND = 20;
	/**
	 * Design choice: whoever goes on in a quarter of the time gets on well enough, as between the arrows of several archers. Cost: the way to them takes
	 * up to four times as long.
	 */
	private static final int PAYS = 3;

	/** There is no hurry. */
	public static final int ANY_TIME = 1000;

	private int waited;
	private boolean over;

	/**
	 * In how many ticks the player has to do something that gets them on, or {@link #ANY_TIME}. When they have waited for a round, they have one more
	 * to choose the best moment of it, and less in each tick, so that this moment does come.
	 *
	 * @param passes whether what they wait for is over by itself soon, whatever they do, such as a creeper that swells: then there is no hurry
	 */
	public int within(boolean passes) {
		return over && !passes ? Math.max(0, 2 * ROUND - waited) : ANY_TIME;
	}

	/** To be called in each tick in which the player has hit a mob. */
	public void hit() {
		waited = 0;
		over = false;
	}

	/**
	 * To be called in any other tick of a fight. A few steps do not count as much as a hit, but each makes up for some of the ticks that were waited.
	 *
	 * @param goes   whether the player goes on to where they want to be, or could neither do that nor hit something soon
	 * @param passes as in {@link #within}; such a tick does not count, so that they are in no more of a hurry afterwards than before
	 */
	public void tick(boolean goes, boolean passes) {
		if (passes) return;
		waited = Math.max(0, waited + (goes ? -PAYS : 1));
		over = over ? waited > 0 : waited > ROUND;
	}
}
