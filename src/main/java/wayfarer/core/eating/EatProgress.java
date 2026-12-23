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
	/**
	 * Design choice: how long the player may seem not to eat, because what the server tells about the item in hand can come before it says
	 * that this one is eaten. It takes one round trip, estimated well below a second. Cost: the AI hears that much later that they stopped.
	 */
	private static final int REACTION = WaitLimits.SECOND;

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

	/** Whether the player is eating, so that letting go of the key ends it. */
	public boolean eating() {
		return started && !eaten();
	}

	public boolean eaten() {
		return settled > 0;
	}

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param using whether the player is eating it, which the client knows as soon as the key is pressed
	 * @param fewer whether there is less of it than before. The client takes it away only when the server says that it is eaten; but while
	 *              the player still eats, they have thrown one away.
	 */
	public State tick(boolean using, boolean fewer) {
		if (eaten() || started && fewer && !using) return ++settled > SETTLING ? State.DONE : State.EATEN;
		if (!started && !using) return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.STARTING;
		started = true;
		if (!using && ++stopped > REACTION) return State.STOPPED;
		return ++held > most ? State.UNCONFIRMED : State.EATING;
	}
}
