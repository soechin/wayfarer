package wayfarer.core.escaping;

/**
 * How far a player has come who gets out of lava: ashore first, then away from the edge, and then out of the fire. Measured: without getting health
 * back, the fire takes 14 more of the 20 that a player has, so it kills whoever was in lava for 2 seconds.
 */
public final class EscapeProgress {
	/** What the player does next. */
	public enum Next {
		/** Swims to the nearest shore. */
		ASHORE,
		/** Walks away from what hurts beside the shore. */
		AWAY,
		/** Pours a bucket of water over themselves. */
		POUR,
		/** Takes the water back into the bucket. */
		TAKE_BACK,
		/** Walks into water nearby. */
		BATHE,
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

	private int swims;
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

	/**
	 * What comes next, at the beginning and whenever the last part is over, however it went, or when it is not possible.
	 *
	 * @param burns whether the player is on fire and it hurts them
	 */
	public Next next(boolean inLava, boolean burns) {
		if (inLava) {
			walked = false;
			return swims++ < SWIMS ? Next.ASHORE : Next.STUCK;
		}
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
		return Next.OUT;
	}
}
