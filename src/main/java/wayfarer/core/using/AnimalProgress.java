package wayfarer.core.using;

import wayfarer.core.control.WaitLimits;

/**
 * Follows the use of an item on an animal, one game tick at a time: from the click until the server shows what came of it. When nothing
 * does, as with one that was fed just now, another animal is tried. What takes several uses, such as to tame one, goes on after
 * {@link State#DONE}.
 */
public final class AnimalProgress {
	public enum State {
		/** Aim at the animal and click. */
		CLICKING,
		/** Wait for the server. */
		WAITING,
		/** The server has done it. For another use, aim and click in this tick. */
		DONE,
		/** Nothing came of it: go on with another animal, and aim and click in this tick. */
		NEXT,
		/** Nothing came of it with as many as are tried. */
		GIVEN_UP,
		/** No click was possible for as long as the player waits for one: something is in the way, or no animal comes. */
		BLOCKED
	}

	/** Design choice: so that the answer comes within seconds. Cost: with more of them around that do not eat now, the others are not tried. */
	static final int MOST_ANIMALS = 5;

	private final int patience;
	/** For how many ticks no click was possible, before all uses together. */
	private int blocked;
	private int tried;
	private boolean waiting;
	private int waited;
	private int uses;

	/** @param patience for how many game ticks the player waits in all until they can click */
	public AnimalProgress(int patience) {
		this.patience = patience;
	}

	/**
	 * Derived: the most game ticks from the first {@link #tick} to the end.
	 *
	 * @param uses how often the item is used at most
	 */
	public static int maxTicks(int patience, int uses) {
		return patience + (uses + MOST_ANIMALS - 1) * (WaitLimits.REACTION + 1);
	}

	/** How often the server has done it. */
	public int uses() {
		return uses;
	}

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param clicked whether the last tick made the click
	 * @param worked  whether the server has shown that it did something
	 */
	public State tick(boolean clicked, boolean worked) {
		if (!waiting) {
			if (!clicked) return ++blocked > patience ? State.BLOCKED : State.CLICKING;
			waiting = true;
			waited = 0;
		}
		if (worked) {
			waiting = false;
			uses++;
			return State.DONE;
		}
		// Vanilla does not say when an animal does not take what it is given. Cost: when the server takes longer to answer, a second one is fed, too.
		if (++waited <= WaitLimits.REACTION) return State.WAITING;
		waiting = false;
		return ++tried < MOST_ANIMALS ? State.NEXT : State.GIVEN_UP;
	}
}
