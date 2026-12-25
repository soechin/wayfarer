package wayfarer.core.control;

/**
 * Follows a click that changes one block, such as placing one, one game tick at a time: from aiming until the server has confirmed the
 * change. The client makes the change on its own first, and the server may take it back.
 */
public final class ClickProgress {
	public enum State {
		/** Aim and click. */
		CLICKING,
		/** The block has changed on the client; wait for the server. */
		CONFIRMING,
		/** The server says that it has changed. */
		DONE,
		/** No click was possible for a while: something is in the way. */
		BLOCKED,
		/** The server took the change back. */
		TAKEN_BACK,
		/** The server did not answer. */
		UNCONFIRMED
	}

	/** Derived: the most game ticks from the first {@link #tick} to a final state. */
	public static final int MAX_TICKS = WaitLimits.BLOCKED + WaitLimits.UNCONFIRMED + 1;

	private int blocked;
	private int waited;
	/** The number of the last change sent to the server with the click, or -1 before that. */
	private int sent = -1;

	/** Whether the click still has to be made, rather than the server waited for. */
	public boolean clicking() {
		return sent < 0;
	}

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param clicked      whether the last tick made the click; the server may have answered already
	 * @param changed      whether the block has changed in the client's world
	 * @param lastSent     the number of the last block change the client sent to the server
	 * @param acknowledged the number of the last block change the server has answered
	 */
	public State tick(boolean clicked, boolean changed, int lastSent, int acknowledged) {
		if (clicking()) {
			if (!clicked) return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.CLICKING;
			sent = lastSent;
		}
		if (acknowledged < sent) return ++waited > WaitLimits.UNCONFIRMED ? State.UNCONFIRMED : State.CONFIRMING;
		return changed ? State.DONE : State.TAKEN_BACK;
	}

	/**
	 * What the player was doing, for the AI, when the action ends early with the click in this state. The server nearly always goes on with
	 * a click that it has not answered yet.
	 */
	public static String soFar(String doing, State state) {
		return doing + (state == State.CONFIRMING || state == State.UNCONFIRMED ? ", after a click that the server had not confirmed yet" : "");
	}
}
