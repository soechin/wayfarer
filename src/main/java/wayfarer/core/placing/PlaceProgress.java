package wayfarer.core.placing;

import wayfarer.core.control.WaitLimits;

/**
 * Follows the placing of one block, one game tick at a time: from aiming until the server has confirmed the block. The client
 * puts the block there on its own first, and the server may take it back.
 */
public final class PlaceProgress {
	public enum State {
		/** Aim and click. */
		PLACING,
		/** The block is there on the client; wait for the server. */
		CONFIRMING,
		/** The server says the block is there. */
		PLACED,
		/** No click was possible for a while: something is in the way. */
		BLOCKED,
		/** The server took the block back. */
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

	/** Whether the block still has to be placed, rather than the server waited for. */
	public boolean placing() {
		return sent < 0;
	}

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param clicked      whether the last tick clicked where vanilla places the block; the server may have answered already
	 * @param there        whether the block is there in the client's world
	 * @param lastSent     the number of the last block change the client sent to the server
	 * @param acknowledged the number of the last block change the server has answered
	 */
	public State tick(boolean clicked, boolean there, int lastSent, int acknowledged) {
		if (placing()) {
			if (!clicked) return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.PLACING;
			sent = lastSent;
		}
		if (acknowledged < sent) return ++waited > WaitLimits.UNCONFIRMED ? State.UNCONFIRMED : State.CONFIRMING;
		return there ? State.PLACED : State.TAKEN_BACK;
	}
}
