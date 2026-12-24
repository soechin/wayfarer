package wayfarer.core.repairing;

import wayfarer.core.control.WaitLimits;

/** Follows what the server answers when it was asked for something in an anvil or a grindstone, one game tick at a time. One for each time it is asked. */
public final class Answer {
	public enum State {
		/** Wait for the server. */
		WAITING,
		/** It has told everything. */
		TOLD,
		/** It did not answer. */
		SILENT
	}

	/** Derived: the most game ticks until {@link State#TOLD}, when the answer comes in the last one before {@link State#SILENT} would. */
	public static final int MAX_TICKS = WaitLimits.UNCONFIRMED + 2;

	private int waited;
	private boolean answered;

	/** @param answers whether the server has told something since it was asked */
	public State tick(boolean answers) {
		// The server sends numbers, such as the levels it costs, right after what is in the slots, which can be a tick later here.
		if (answered) return State.TOLD;
		answered = answers;
		return answered || ++waited <= WaitLimits.UNCONFIRMED ? State.WAITING : State.SILENT;
	}
}
