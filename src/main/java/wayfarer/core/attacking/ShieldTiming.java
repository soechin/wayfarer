package wayfarer.core.attacking;

/** When a player who has a shield hits, for which they lower it: not when something is about to hurt them. */
public final class ShieldTiming {
	/**
	 * How long the player is open to blows after a hit. Vanilla: a shield blocks 5 ticks after it was raised ({@code
	 * BlocksAttacks.blockDelaySeconds}). Design choice: 2 more for the way to the server and back. Cost: on a slower server some blows get
	 * through.
	 */
	public static final int OPEN = 5 + 2;
	/**
	 * Design choice: a mob that can hit does so in this time, and one that does not must not keep the player from hitting. Cost: among
	 * several mobs, which hit by turns, some blows get through.
	 */
	static final int PATIENCE = Melee.BETWEEN_BLOWS;

	private int waited;

	/**
	 * Whether to hit in this tick, in which the player could hit something.
	 *
	 * @param danger whether something can hurt them within {@link #OPEN} ticks
	 */
	public boolean mayHit(boolean danger) {
		if (danger && ++waited <= PATIENCE) return false;
		waited = 0;
		return true;
	}
}
