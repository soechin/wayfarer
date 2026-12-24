package wayfarer.core.control;

/**
 * Follows the screen of a block that the server had not opened yet when the action that clicked on the block was over, one game tick at a
 * time. Vanilla: the server answers a click at the end of its tick, after it has opened the screen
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

	private final int sent;
	/** Whether the server had answered the click a tick ago. */
	private boolean answered;
	private int waited;

	/** @param sent the number of the click */
	public LateScreen(int sent) {
		this.sent = sent;
	}

	/**
	 * What to do in this tick.
	 *
	 * @param open         whether such a screen is open
	 * @param lastSent     the number of the last click that the client sent to the server
	 * @param acknowledged the number of the last click that the server has answered
	 */
	public State tick(boolean open, int lastSent, int acknowledged) {
		// What opens from now on is for a later click, of the player or of the next action.
		if (answered && lastSent > sent) return State.OVER;
		if (open) return State.CLOSING;
		answered = acknowledged >= sent;
		return !answered || ++waited <= LATER ? State.WAITING : State.OVER;
	}
}
