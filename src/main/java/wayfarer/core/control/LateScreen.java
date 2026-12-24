package wayfarer.core.control;

/**
 * Follows the screen of a block or a mob that the server had not opened yet when the action that clicked on it was over, one game tick at a
 * time. Vanilla: the server answers a click on a block at the end of its tick, after it has opened the screen
 * ({@code ServerGamePacketListenerImpl.handleUseItemOn}, {@code tick}).
 */
public final class LateScreen {
	public enum State {
		/** It can still open. */
		WAITING,
		/** It is open: close it, and that is all. */
		CLOSING,
		/** The server did not open it. */
		OVER
	}

	/**
	 * Design choice: how long it can still open after the server has answered the click, for a server with mods or plugins that open it a little
	 * later than vanilla. Cost: when it opened none, a screen of the same kind that the player opens in this second without a click on a block,
	 * such as that of a minecart with a chest, closes.
	 */
	public static final int LATER = WaitLimits.SECOND;

	/**
	 * Design choice: how long it can still open after a click that the server never answers, as one on a mob: as long as an action waits for it.
	 * Cost: one that comes even later stays open.
	 */
	public static final int UNANSWERED = WaitLimits.UNCONFIRMED;

	private final int sent;
	private final int later;
	/** Whether the server had answered the click a tick ago, or never does. */
	private boolean answered;
	private int waited;

	/** @param sent the number of the click */
	public LateScreen(int sent) {
		this(sent, LATER, false);
	}

	private LateScreen(int sent, int later, boolean answered) {
		this.sent = sent;
		this.later = later;
		this.answered = answered;
	}

	/**
	 * For a click that the server never answers.
	 *
	 * @param sent its number among those, which only the client counts
	 */
	public static LateScreen unanswered(int sent) {
		return new LateScreen(sent, UNANSWERED, true);
	}

	/**
	 * What to do in this tick.
	 *
	 * @param open         whether such a screen is open
	 * @param lastSent     the number of the last click that the client sent to the server
	 * @param acknowledged the number of the last click that the server has answered, if it answers them
	 */
	public State tick(boolean open, int lastSent, int acknowledged) {
		// What opens from now on is for a later click, of the player or of the next action.
		if (answered && lastSent > sent) return State.OVER;
		if (open) return State.CLOSING;
		answered |= acknowledged >= sent;
		return !answered || ++waited <= later ? State.WAITING : State.OVER;
	}
}
