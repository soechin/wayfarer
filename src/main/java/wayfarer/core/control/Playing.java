package wayfarer.core.control;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Whether the AI is playing, also while it thinks about its next call. The MCP threads say when it calls a tool; the rest is for the client
 * thread.
 */
public final class Playing {
	/**
	 * Design choice: well above the longest time between two calls. Measured: 22 seconds in two rounds of real play. Cost: for this long after
	 * the AI has stopped, the player still does some things by themselves. And while an AI thinks for longer, the player does not fight back, get out
	 * of lava or stay afloat.
	 */
	static final int LONGEST_THOUGHT = 30 * WaitLimits.SECOND;

	private final AtomicBoolean called = new AtomicBoolean();
	private int left;

	/** The AI has called a tool. */
	void called() {
		called.set(true);
	}

	/** @param acting whether an action of the AI is running in this game tick */
	public void tick(boolean acting) {
		left = called.getAndSet(false) || acting ? LONGEST_THOUGHT : Math.max(0, left - 1);
	}

	/** A call counts at once, because no game tick is counted while a singleplayer world is paused. */
	public boolean goesOn() {
		return called.get() || left > 0;
	}
}
