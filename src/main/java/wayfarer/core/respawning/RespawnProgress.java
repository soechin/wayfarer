package wayfarer.core.respawning;

import wayfarer.core.control.WaitLimits;

/** Follows a dead player coming back to life, one game tick at a time: from asking the server until the world around them has loaded. */
public final class RespawnProgress {
	public enum State {
		/** Ask the server. */
		ASKING,
		/** Wait for the server, or for the world to load. */
		WAITING,
		/** The player is alive and can go on. */
		DONE,
		/** The player came back, and died before the world around them had loaded. */
		DIED_AGAIN,
		/** The player is alive, but the world around them did not load. */
		NOT_LOADED,
		/** The server did not answer. */
		UNCONFIRMED
	}

	/** Derived: the most game ticks from the first {@link #tick} to a final state. It asks in the first one, and the last one ends it. */
	public static final int MAX_TICKS = 1 + WaitLimits.UNCONFIRMED + WaitLimits.LOADING + 1;

	private boolean asked;
	private int unanswered;
	private int loading;

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param alive  whether the player is alive, also because they came back without being asked for
	 * @param loaded whether the world around the player has loaded, so that they can move
	 */
	public State tick(boolean alive, boolean loaded) {
		if (alive) {
			if (loaded) return State.DONE;
			return ++loading > WaitLimits.LOADING ? State.NOT_LOADED : State.WAITING;
		}
		if (loading > 0) return State.DIED_AGAIN;
		if (!asked) {
			asked = true;
			return State.ASKING;
		}
		return ++unanswered > WaitLimits.UNCONFIRMED ? State.UNCONFIRMED : State.WAITING;
	}
}
