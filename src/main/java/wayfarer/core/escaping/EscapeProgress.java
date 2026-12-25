package wayfarer.core.escaping;

/** How far a player has come who gets out of lava: ashore first, and then away from the edge. */
public final class EscapeProgress {
	/** What the player does next. */
	public enum Next {
		/** Swims to the nearest shore. */
		ASHORE,
		/** Walks away from what hurts beside the shore. */
		AWAY,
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

	/**
	 * Whether the player gets out by themselves. Not one who rides or flies, because the keys do something else then.
	 *
	 * @param inLava whether a part of the body is in lava
	 */
	public static boolean leaves(boolean inLava, boolean rides, boolean flies) {
		return inLava && !rides && !flies;
	}

	/** What comes next, at the beginning and whenever the last part is over, however it went. */
	public Next next(boolean inLava) {
		if (inLava) {
			walked = false;
			return swims++ < SWIMS ? Next.ASHORE : Next.STUCK;
		}
		if (walked) return Next.OUT;
		walked = true;
		return Next.AWAY;
	}
}
