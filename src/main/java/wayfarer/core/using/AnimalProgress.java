package wayfarer.core.using;

import wayfarer.core.control.WaitLimits;

/**
 * Follows the use of an item on an animal, one game tick at a time: from the click until the server shows what came of it. When nothing
 * does, as with one that was fed just now, another animal is tried.
 */
public final class AnimalProgress {
	public enum State {
		/** Aim at the animal and click. */
		CLICKING,
		/** Wait for the server. */
		WAITING,
		/** The server has done it. */
		DONE,
		/** Nothing came of it: go on with another animal, and aim and click in this tick. */
		NEXT,
		/** Nothing came of it with as many as are tried. */
		GIVEN_UP,
		/** No click was possible for a while: something is in the way. */
		BLOCKED
	}

	/**
	 * Design choice: vanilla does not say when an animal does not take what it is given, so it counts as that when nothing came of it in one
	 * second. An answer takes one round trip, estimated well below that on a server that can be played on. Cost: when it takes longer, a
	 * second animal is fed, too.
	 */
	private static final int REACTION = WaitLimits.SECOND;
	/** Design choice: so that the answer comes within seconds. Cost: with more of them around that do not eat now, the others are not tried. */
	private static final int MOST_ANIMALS = 5;
	/** Derived: the most game ticks from the first {@link #tick} to a final state. */
	public static final int MAX_TICKS = WaitLimits.BLOCKED + MOST_ANIMALS * (REACTION + 1);

	private int blocked;
	private int tried;
	private boolean waiting;
	private int waited;

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param clicked whether the last tick made the click
	 * @param worked  whether the server has shown that it did something
	 */
	public State tick(boolean clicked, boolean worked) {
		if (!waiting) {
			if (!clicked) return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.CLICKING;
			waiting = true;
			waited = 0;
		}
		if (worked) return State.DONE;
		if (++waited <= REACTION) return State.WAITING;
		waiting = false;
		return ++tried < MOST_ANIMALS ? State.NEXT : State.GIVEN_UP;
	}
}
