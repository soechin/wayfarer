package wayfarer.core.control;

/**
 * Follows one visit to a block with a screen, such as a furnace, one game tick at a time: from opening it, over moving all items in a
 * single tick and what the block then does with them, until the server would have put them back. Vanilla: it only answers a click when it does not agree with it
 * ({@code AbstractContainerMenu.broadcastChanges}).
 */
public final class StationProgress {
	/** The block on the player's screen. */
	public enum Menu {
		/** It is not open, or the server has not sent what is in it yet. */
		CLOSED,
		OPEN,
		/** It was open and is closed. */
		GONE
	}

	public enum State {
		/** Open the block, or wait until nothing is in the way. */
		OPENING,
		/** Wait for the server. */
		WAITING,
		/** Look at what is in it, and move the items. */
		MOVING,
		/** Wait for what the block does with the items while its screen is open, and go on with it. */
		WORKING,
		/** The items are where they belong. */
		DONE,
		/** The block could not be clicked on for a while: something is in the way. */
		BLOCKED,
		/** Its screen was gone too early. */
		CLOSED,
		/** The server put the items back. */
		TAKEN_BACK,
		/** The server did not answer. */
		UNCONFIRMED
	}

	/**
	 * Derived: a tick for each state that ends or goes on to the next one, and as long for the server to put items back as it may take
	 * to open the block. The ticks in {@link State#WORKING} come on top of that.
	 */
	public static final int MAX_TICKS = WaitLimits.BLOCKED + 2 * WaitLimits.UNCONFIRMED + 4;

	private int blocked;
	/** How many ticks the server has taken to open the block. */
	private int answer;
	/** Whether the block was open a tick ago. */
	private boolean open;
	private boolean moved;
	private int waited;

	/** Whether {@link State#MOVING} has come, by when the server has told everything about the block. */
	public boolean looked() {
		return moved;
	}

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param clicked whether the block has been clicked on
	 * @param worked  whether the block has done all that it has to do with the items
	 * @param kept    whether the items are still where they have been moved to
	 */
	public State tick(Menu menu, boolean clicked, boolean worked, boolean kept) {
		if (menu == Menu.GONE) return State.CLOSED;
		if (menu == Menu.CLOSED) {
			if (clicked) return ++answer > WaitLimits.UNCONFIRMED ? State.UNCONFIRMED : State.WAITING;
			return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.OPENING;
		}
		if (!open) {
			// The server sends other numbers, such as how far a furnace is, right after what is in it, which can be a tick later here.
			open = true;
			return State.WAITING;
		}
		if (!moved) {
			moved = true;
			return State.MOVING;
		}
		if (!worked) return State.WORKING;
		// Design choice: a tick more than opening it took. Cost: when the server is slower this time, the AI does not hear that it put them back.
		if (++waited <= answer + 1) return State.WAITING;
		return kept ? State.DONE : State.TAKEN_BACK;
	}
}
