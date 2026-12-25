package wayfarer.core.control;

/** Follows clicks into the inventory, one game tick at a time: from asking the server to move the items until it has done so. */
public final class InventoryProgress {
	public enum State {
		/** Wait until the player has closed their screen, or for the server. */
		WAITING,
		/** Ask the server to move the items. */
		MOVING,
		/** The server has moved them. */
		DONE,
		/** The player had a screen open for a while. */
		BLOCKED,
		/** The server did not move them. */
		UNCONFIRMED
	}

	/** Derived: the most game ticks from the first {@link #tick} to a final state. It asks in one tick, and the last one ends it. */
	public static final int MAX_TICKS = WaitLimits.BLOCKED + 1 + WaitLimits.UNCONFIRMED + 1;

	private int blocked;
	private boolean asked;
	private int waited;

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param screen whether the player has a screen open
	 * @param moved  whether the server has moved the items
	 */
	public State tick(boolean screen, boolean moved) {
		if (!asked) {
			if (screen) return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.WAITING;
			asked = true;
			return State.MOVING;
		}
		if (moved) return State.DONE;
		return ++waited > WaitLimits.UNCONFIRMED ? State.UNCONFIRMED : State.WAITING;
	}

	/** What the player was doing, for the AI, when the action ends early. The server goes on with what it has been asked for. */
	public String soFar(String doing) {
		return doing + (asked ? ", which may be done by now" : "");
	}
}
