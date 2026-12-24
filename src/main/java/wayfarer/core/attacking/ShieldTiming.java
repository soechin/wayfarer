package wayfarer.core.attacking;

import java.util.Collection;

/** When a player who is behind a shield lowers it to hit: not when a mob is about to hit or to explode. */
public final class ShieldTiming {
	/** Since when a mob has not hit that has not hit at all. */
	public static final int NEVER = Integer.MAX_VALUE;

	/** Vanilla: how often a mob hits that stays at the player ({@code MeleeAttackGoal.resetAttackCooldown}). */
	private static final int BETWEEN_BLOWS = 20;
	/**
	 * How long the player is open to blows after a hit. Vanilla: a shield blocks 5 ticks after it was raised ({@code
	 * BlocksAttacks.blockDelaySeconds}). Design choice: 2 more for the way to the server and back. Cost: on a slower server some blows get
	 * through.
	 */
	static final int OPEN = 5 + 2;
	/**
	 * Design choice: a mob that can hit does so in this time, and one that does not must not keep the player from hitting. Cost: among
	 * several mobs, which hit by turns, some blows get through.
	 */
	static final int PATIENCE = BETWEEN_BLOWS;

	private int waited;

	/**
	 * Whether to lower it in this tick, in which the player could hit something.
	 *
	 * @param sinceBlows for each mob that is near enough to hit the player, how many game ticks ago it did so last, or {@link #NEVER}
	 * @param untilBlast in how many game ticks a creeper explodes, or more than that when none is about to
	 */
	public boolean mayLower(Collection<Integer> sinceBlows, int untilBlast) {
		boolean danger = untilBlast <= OPEN || sinceBlows.stream().anyMatch(since -> since > BETWEEN_BLOWS - OPEN);
		if (danger && ++waited <= PATIENCE) return false;
		waited = 0;
		return true;
	}
}
