package wayfarer.core.writing;

import wayfarer.core.control.LateScreen;
import wayfarer.core.control.WaitLimits;

/**
 * Follows writing on a sign, one game tick at a time: from the click on it, after which the server opens its screen, over closing that with the
 * text in it, until the server has told the sign with the text. Vanilla: when the player may not write on it, the server does not say so
 * ({@code SignBlock.useWithoutItem}, {@code SignBlockEntity.updateSignText}).
 */
public final class SignProgress {
	public enum State {
		/** Click on it, or wait until nothing is in the way. */
		OPENING,
		/** Wait for the server. */
		WAITING,
		/** Write the text, and close the screen. */
		WRITING,
		/** The text is there. */
		DONE,
		/** The sign could not be clicked on for a while: something is in the way. */
		BLOCKED,
		/** The server did not open the screen. */
		NOT_OPENED,
		/** The server did not tell the sign with the text. */
		UNCONFIRMED
	}

	/** Derived: besides waiting, the tick in which the text is written and the last one. */
	public static final int MAX_TICKS = WaitLimits.BLOCKED + 2 * WaitLimits.UNCONFIRMED + 2;

	private int blocked;
	private boolean written;
	private int waited;
	/** For how many ticks the server has answered the click. */
	private int answered;

	/** Whether {@link State#WRITING} has come, so that the text can be there. */
	public boolean written() {
		return written;
	}

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param clicked  whether the sign has been clicked on
	 * @param answered whether the server has answered the click, which it does after it has opened the screen
	 * @param open     whether the screen is open
	 * @param there    whether the server has told the sign with another text than before
	 */
	public State tick(boolean clicked, boolean answered, boolean open, boolean there) {
		if (written) {
			if (there) return State.DONE;
			return ++waited > WaitLimits.UNCONFIRMED ? State.UNCONFIRMED : State.WAITING;
		}
		if (open) {
			written = true;
			waited = 0;
			return State.WRITING;
		}
		if (!clicked) return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.OPENING;
		// As long as a screen can come late, see LateScreen.
		if (answered && ++this.answered > LateScreen.LATER) return State.NOT_OPENED;
		return ++waited > WaitLimits.UNCONFIRMED ? State.NOT_OPENED : State.WAITING;
	}
}
