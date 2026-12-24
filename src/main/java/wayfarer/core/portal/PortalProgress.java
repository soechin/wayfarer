package wayfarer.core.portal;

import wayfarer.core.control.WaitLimits;

/** Follows a player who has got into a portal, one game tick at a time: until it has taken them away and the world there has loaded. */
public final class PortalProgress {
	public enum State {
		/** Wait for the portal, or for the world on the other side to load. */
		WAITING,
		/** The player is on the other side and can go on. */
		THROUGH,
		/** The player is on the other side, but the world around them did not load. */
		NOT_LOADED,
		/** The player is not in the portal any more, and still on this side. */
		OUTSIDE,
		/** The portal did not take the player away. */
		NOT_TAKEN
	}

	/**
	 * Design choice: a nether portal takes the player after 4 seconds (vanilla {@code GameRules.PLAYERS_NETHER_PORTAL_DEFAULT_DELAY}), and
	 * the first time the server also makes the land and the portal on the other side, for which the rest leaves room. Cost: where a server
	 * lets nobody through, the AI waits this long to hear it.
	 */
	public static final int TAKING = 30 * WaitLimits.SECOND;
	/** Derived: the most game ticks from the first {@link #tick} to a final state, which the last one brings. */
	public static final int MAX_TICKS = TAKING + WaitLimits.LOADING + 1;

	private int taking;
	private int loading;

	/**
	 * What came of the last tick.
	 *
	 * @param away   whether the player is on the other side
	 * @param loaded whether the world around the player has loaded, so that they can move
	 * @param inside whether the player is in the portal, while they are still on this side
	 */
	public State tick(boolean away, boolean loaded, boolean inside) {
		if (away) {
			if (loaded) return State.THROUGH;
			return ++loading > WaitLimits.LOADING ? State.NOT_LOADED : State.WAITING;
		}
		if (!inside) return State.OUTSIDE;
		return ++taking > TAKING ? State.NOT_TAKEN : State.WAITING;
	}
}
