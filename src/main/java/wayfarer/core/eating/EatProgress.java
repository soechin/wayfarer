package wayfarer.core.eating;

import wayfarer.core.control.WaitLimits;

/** Follows eating or drinking one thing, one game tick at a time: from taking it in hand until the server has said that it is eaten. */
public final class EatProgress {
	public enum State {
		/** Take it in hand and press the use key. */
		STARTING,
		/** Hold the key. */
		EATING,
		/** It is eaten, and the key is up. Wait for the rest of what the server tells about it. */
		EATEN,
		/** Everything is known. */
		DONE,
		/** The server has said that it is eaten, and has not done it. */
		GIVEN_BACK,
		/** The player could not start for a while. */
		BLOCKED,
		/** The player no longer eats, and it is not eaten. */
		STOPPED,
		/** The server did not say that it is eaten. */
		UNCONFIRMED
	}

	/**
	 * Derived: that it is eaten and the effects come in one tick of the server ({@code ServerPlayer.completeUsingItem}, {@code doTick}).
	 * The empty bottle of a stack, and that the player no longer uses an item, come in its next one. The latter would end another meal
	 * that began before it. One more tick, because the client and the server do not tick at the same moment.
	 */
	private static final int SETTLING = 2;

	/** The most ticks from the first one in which the player eats until it is eaten. */
	private final int most;
	private int blocked;
	private boolean started;
	private int held;
	private int stopped;
	private int settled;

	/** @param ticks how long eating it takes */
	public EatProgress(int ticks) {
		most = ticks + WaitLimits.UNCONFIRMED;
	}

	/** Derived: the most game ticks from the first {@link #tick} to a final state. */
	public int maxTicks() {
		return WaitLimits.BLOCKED + most + SETTLING + 1;
	}

	public boolean eaten() {
		return settled > 0;
	}

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param using    whether the player is eating it, which the client knows as soon as the key is pressed
	 * @param finished whether the server has said that it is eaten. That there is less of it says nothing: the player can have thrown it away
	 *                 or taken it in the other hand.
	 * @param used     whether the player has less of it now, or more food points, than just before that. Vanilla: the server says it first and does
	 *                 it then ({@code ServerPlayer.completeUsingItem}). When something on the server stops it in between, the client, which eats at
	 *                 that word, gets back what it had.
	 */
	public State tick(boolean using, boolean finished, boolean used) {
		if (started && finished) return ++settled <= SETTLING ? State.EATEN : used ? State.DONE : State.GIVEN_BACK;
		if (!started && !using) return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.STARTING;
		started = true;
		// What the server tells about the item in hand can come before it says that this one is eaten. Cost: the AI hears later that they stopped.
		if (!using && ++stopped > WaitLimits.REACTION) return State.STOPPED;
		return ++held > most ? State.UNCONFIRMED : State.EATING;
	}
}
