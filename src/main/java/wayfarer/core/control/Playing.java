package wayfarer.core.control;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Whether the AI is playing, also while it thinks about its next call. It is as long as it listens to the server, however long it thinks. The MCP threads
 * say when it listens and when it calls a tool; the rest is for the client thread.
 */
public final class Playing {
	/**
	 * Design choice, only for an AI that does not listen, so that nothing tells when it has gone: above 99% of the times between two calls. Measured in 14
	 * conversations of real play: 5 of 2376 were longer. Cost: for this long after the AI has stopped, the player still does some things by themselves. And
	 * while such an AI thinks for longer, up to 223 seconds after a message of the user in the same conversations, the player does not fight back, get out
	 * of lava or stay afloat, and the pause menu opens.
	 */
	static final int LONGEST_THOUGHT = 30 * WaitLimits.SECOND;

	private final AtomicBoolean called = new AtomicBoolean();
	private final AtomicInteger listeners = new AtomicInteger();
	private int left;

	/** The AI has called a tool. */
	void called() {
		called.set(true);
	}

	/** The AI has begun to listen to the server, or has stopped to, which it does when it ends. */
	public void listens(boolean begins) {
		listeners.addAndGet(begins ? 1 : -1);
	}

	/** @param acting whether an action of the AI is running in this game tick */
	public void tick(boolean acting) {
		left = called.getAndSet(false) || acting ? LONGEST_THOUGHT : Math.max(0, left - 1);
	}

	/** A call counts at once, because no game tick is counted while a singleplayer world is paused. */
	public boolean goesOn() {
		return listeners.get() > 0 || called.get() || left > 0;
	}
}
