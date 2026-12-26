package wayfarer.core.escaping;

/** How a player who falls saves themselves with a bucket of water: they pour it where they come down, fall into it, and take it back. */
public final class Splash {
	/** What to do in the coming tick. */
	public enum Move {
		NOTHING,
		/** They take the bucket in hand and sneak, because then water does not go into a block such as leaves, on top of which they would stand dry. */
		GET_READY, POUR,
		/** The water is there, and they are not. */
		FALL, TAKE_BACK
	}

	/** Design choice: for how many ticks they try to take the water back. Cost: when something is in the way for longer, it stays there. */
	static final int TRIES = 20;

	/** How often since they poured it. */
	private int tried;

	/**
	 * Asked in every tick.
	 *
	 * @param hurts   whether they come down soon, and so hard that it hurts
	 * @param reaches whether a click now puts the water there
	 * @param poured  whether the water that they have poured is there
	 * @param down    whether they are in it, or on the ground
	 */
	public Move next(boolean hurts, boolean reaches, boolean poured, boolean down) {
		if (!poured) {
			if (!hurts) return Move.NOTHING;
			if (!reaches) return Move.GET_READY;
			tried = 0;
			return Move.POUR;
		}
		if (!down) return Move.FALL;
		return tried++ < TRIES ? Move.TAKE_BACK : Move.NOTHING;
	}
}
