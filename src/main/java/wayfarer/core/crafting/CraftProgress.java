package wayfarer.core.crafting;

import wayfarer.core.control.WaitLimits;

/**
 * Follows the crafting of one item, one game tick at a time: from opening the crafting table, if it takes one, until the server has
 * confirmed the last craft. Each craft is laid out by the server and taken out before the next one, so that the client, which moves
 * what it takes on its own first, expects the same as the server does.
 */
public final class CraftProgress {
	/** What can be done with the grid. */
	public enum Grid {
		/** The recipe can be laid out. */
		READY,
		/** Not now: the crafting table is not open yet, or without one the player has a screen open. */
		BUSY,
		/** The crafting table was open and is closed, or without one the player has opened another container, such as a chest. */
		GONE
	}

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
		/** The grid was gone too early. */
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
	 * @param grid     whether the grid can be used
	 * @param clicked  whether the crafting table has been clicked on
	 * @param result   whether the server has laid out the recipe, and what it makes can be taken out
	 * @param contents the number that the server gives the contents of the menu, another one whenever it changes them
	 * @param carried  how many of the item the player carries on the client
	 */
	public State tick(Grid grid, boolean clicked, boolean result, int contents, int carried) {
		// Without a crafting table, a container that opens between two crafts only holds up the next one.
		boolean closed = grid == Grid.GONE && (table || laid);
		if (taken) {
			boolean answered = contents != this.contents;
			// The answer can also be to something else, such as an item picked up, so that the craft is not there yet.
			if (!closed && (!answered || carried < expected)) return waiting(answered ? State.TAKEN_BACK : State.UNCONFIRMED);
			// Cost: when the server closed the grid before it heard of the taking, this counts a craft that it has not done.
			if (carried >= expected) made += makes;
			taken = false;
			laid = false;
			if (made == wanted) return State.DONE;
		}
		if (closed) return State.CLOSED;
		if (laid) {
			if (!result) return waiting(State.UNCONFIRMED);
			taken = true;
			this.contents = contents;
			expected = carried + makes;
			return State.TAKING;
		}
		if (grid == Grid.READY) {
			laid = true;
			return State.LAYING;
		}
		if (clicked) return waiting(State.UNCONFIRMED);
		return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.OPENING;
	}

	private State waiting(State otherwise) {
		return ++waited > patience ? otherwise : State.WAITING;
	}
}
