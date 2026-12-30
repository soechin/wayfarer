package wayfarer.core.sailing;

import wayfarer.core.control.WaitLimits;

/**
 * Follows the one click with which somebody puts a boat onto the water or gets into it, until what the server makes of it is there. There is never a second one,
 * so that there is never a second boat.
 */
public final class BoatClick {
	public enum State {
		/** Aim and click. */
		CLICKING,
		/** The server knows of the click; wait for what comes of it. */
		WAITING,
		/** It has worked. */
		DONE,
		/** No click was possible for a while. */
		BLOCKED,
		/** Nothing has come of it. */
		NOTHING
	}

	/** Derived: the most game ticks until a final state. */
	public static final int MAX_TICKS = WaitLimits.BLOCKED + WaitLimits.UNCONFIRMED;

	private boolean sent;
	private int ticks;

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param clicked whether the last tick made the click
	 * @param worked  whether what it is for is there
	 */
	public State tick(boolean clicked, boolean worked) {
		if (worked) return State.DONE;
		if (!sent && clicked) {
			sent = true;
			ticks = 0;
		}
		ticks++;
		if (sent) return ticks < WaitLimits.UNCONFIRMED ? State.WAITING : State.NOTHING;
		return ticks < WaitLimits.BLOCKED ? State.CLICKING : State.BLOCKED;
	}
}
