package wayfarer.core.crafting;

import wayfarer.core.control.WaitLimits;

/**
 * Follows the crafting of one item, one game tick at a time: from opening the crafting table, if it takes one, until the server has
 * confirmed the last craft. Each craft is laid out by the server and taken out before the next one, so that the client, which moves
 * what it takes on its own first, expects the same as the server does.
 */
public final class CraftProgress {
	public enum State {
		/** Open the crafting table, or wait until the player has closed their screen. */
		OPENING,
		/** Ask the server to lay out the recipe. */
		LAYING,
		/** Wait for the server. */
		WAITING,
		/** Take what the recipe makes out of the grid. */
		TAKING,
		/** The server says that everything is made. */
		DONE,
		/** The grid could not be used for a while: something is in the way. */
		BLOCKED,
		/** The crafting table was closed too early. */
		CLOSED,
		/** The server took back what was made. */
		TAKEN_BACK,
		/** The server did not answer. */
		UNCONFIRMED
	}

	private final boolean table;
	private final int makes;
	private final int wanted;
	/**
	 * How long to wait for the server in all. Design choice: a second for each craft, which takes two round trips, on top of what
	 * any action waits. Cost: when the connection is lost, the AI waits this long.
	 */
	private final int patience;
	private final int maxTicks;
	private int blocked;
	private int waited;
	/** Whether the crafting table has been open. */
	private boolean opened;
	/** Whether the server has been asked to lay out the craft. */
	private boolean laid;
	/** Whether what it makes has been taken out. */
	private boolean taken;
	/** The number of the menu's contents when it was taken out. */
	private int contents;
	/** How many the player has to carry once the server confirms it. */
	private int expected;
	private int made;

	/**
	 * @param table  whether it takes a crafting table
	 * @param makes  how many of the item one craft makes
	 * @param crafts how many crafts to do
	 */
	public CraftProgress(boolean table, int makes, int crafts) {
		this.table = table;
		this.makes = makes;
		this.wanted = makes * crafts;
		this.patience = WaitLimits.UNCONFIRMED + crafts * WaitLimits.SECOND;
		// Derived: every craft is laid out and taken out once, and the last tick ends it.
		this.maxTicks = WaitLimits.BLOCKED + patience + 2 * crafts + 1;
	}

	/** The most game ticks from the first {@link #tick} to a final state. */
	public int maxTicks() {
		return maxTicks;
	}

	/** How many of the item are made for good. */
	public int made() {
		return made;
	}

	/** How many of the item are to be made. */
	public int wanted() {
		return wanted;
	}

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param ready    whether the grid can be used: the crafting table is open, or without one the player has no screen open
	 * @param clicked  whether the crafting table has been clicked on
	 * @param result   whether the server has laid out the recipe, and what it makes can be taken out
	 * @param contents the number that the server gives the contents of the menu, another one whenever it changes them
	 * @param carried  how many of the item the player carries on the client
	 */
	public State tick(boolean ready, boolean clicked, boolean result, int contents, int carried) {
		opened |= ready;
		boolean closed = table && opened && !ready;
		if (taken) {
			if (!closed && contents == this.contents) return waiting();
			if (carried < expected) return State.TAKEN_BACK;
			made += makes;
			taken = false;
			laid = false;
			if (made == wanted) return State.DONE;
		}
		if (closed) return State.CLOSED;
		if (laid) {
			if (!result) return waiting();
			taken = true;
			this.contents = contents;
			expected = carried + makes;
			return State.TAKING;
		}
		if (ready) {
			laid = true;
			return State.LAYING;
		}
		if (clicked) return waiting();
		return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.OPENING;
	}

	private State waiting() {
		return ++waited > patience ? State.UNCONFIRMED : State.WAITING;
	}
}
