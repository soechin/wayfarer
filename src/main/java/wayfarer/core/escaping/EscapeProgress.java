package wayfarer.core.escaping;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Body;

/**
 * How far a player has come who gets out of lava: ashore first, for which they drink and dig if they have to, then away from the edge, and then out of the fire. Measured: without getting health
 * back, the fire takes 14 more of the 20 that a player has, so it kills whoever was in lava for 2 seconds.
 */
public final class EscapeProgress {
	/** What the player does next. */
	public enum Next {
		/** Drinks what keeps lava and fire from hurting them. */
		DRINK,
		/** Digs into an edge that is too high, so that there is a shore. */
		DIG,
		/** Swims to the nearest shore. */
		ASHORE,
		/** Walks away from what hurts beside the shore. */
		AWAY,
		/** Pours a bucket of water over themselves. */
		POUR,
		/** Takes the water back into the bucket. */
		TAKE_BACK,
		/** Walks into water nearby, if they get there alive. */
		BATHE,
		/** Eats or drinks against what the fire takes. */
		EAT,
		/** Nothing: they are out. */
		OUT,
		/** Nothing: they do not get out. */
		STUCK
	}

	/**
	 * Design choice: how often to swim before giving up. The first time can fail because the lava flows or a mob is in the way. Cost: one who does
	 * not burn, as with a potion, tries in vain for so long; the others live for about 3 seconds in lava (measured, without armor).
	 */
	static final int SWIMS = 5;
	/** Design choice: the same for digging, which fails when gravel comes down again and again or a mob is in the way. Cost: as above. */
	static final int DIGS = 5;
	/**
	 * How many steps away a shore is too far to swim there first. Measured: from 3 blocks, the lava alone takes 21 of the 20 health of a player without
	 * armor. Derived: to drink takes 32 ticks, in which it takes 16. Cost: with good armor a potion more than needed.
	 */
	static final int FAR = 3;
	/** The steps to a shore when there is none. */
	public static final int NO_SHORE = Integer.MAX_VALUE;

	/** Vanilla: whoever was in lava burns for 15 seconds after that ({@code Entity.lavaIgnite}). Cost: with Fire Protection it is less. */
	private static final int FIRE = 15 * WaitLimits.SECOND;

	/** Ticks since the player was in lava. */
	private int dry;
	private int swims;
	private int digs;
	private boolean drank;
	private boolean walked;
	private boolean poured;
	private boolean tookBack;
	private boolean bathed;

	/**
	 * Whether the player gets out by themselves. Not one who rides or flies, because the keys do something else then.
	 *
	 * @param inLava whether a part of the body is in lava
	 */
	public static boolean leaves(boolean inLava, boolean rides, boolean flies) {
		return inLava && !rides && !flies;
	}

	/** Whether one who burns lives until they are in water so many steps away. Vanilla: the fire takes 1 health every 20 ticks ({@code Entity.baseTick}). */
	public static boolean reaches(int steps, double health) {
		return health > 1 + steps * Body.walkTicks() / WaitLimits.SECOND;
	}

	/** To be called once a tick. */
	public void tick(boolean inLava) {
		dry = inLava ? 0 : dry + 1;
	}

	/** How much health the fire is still going to take. */
	public double loses() {
		return Math.max(0, FIRE - dry) / (double) WaitLimits.SECOND;
	}

	/**
	 * What comes next for a player in lava, at the beginning and whenever the last part is over, however it went, or when it is not possible.
	 *
	 * @param shore how many steps away it is, or {@link #NO_SHORE}
	 */
	public Next inLava(int shore) {
		walked = false;
		if (shore >= FAR && !drank) {
			drank = true;
			return Next.DRINK;
		}
		if (shore != NO_SHORE) return swims++ < SWIMS ? Next.ASHORE : Next.STUCK;
		// To dig can take longer than a potion works.
		drank = false;
		return digs++ < DIGS ? Next.DIG : Next.STUCK;
	}

	/**
	 * The same for one who is out of the lava.
	 *
	 * @param burns whether the player is on fire and it hurts them
	 * @param eats  whether they have something to eat or drink that helps
	 */
	public Next ashore(boolean burns, boolean eats) {
		if (!walked) {
			walked = true;
			return Next.AWAY;
		}
		if (burns && !poured) {
			poured = true;
			return Next.POUR;
		}
		if (poured && !tookBack) {
			tookBack = true;
			return Next.TAKE_BACK;
		}
		if (burns && !bathed) {
			bathed = true;
			return Next.BATHE;
		}
		if (burns && eats && loses() > 0) {
			// With more health, the water can be near enough.
			bathed = false;
			return Next.EAT;
		}
		return Next.OUT;
	}
}
