package wayfarer.core.control;

import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * What the AI was told last, until it has thought about it. What it has planned comes from before that, so the calls that it had sent by then do nothing more.
 * On any thread, one at a time.
 */
public final class JustTold<T> {
	/** The next step after a call that was sent before the AI knew. */
	public static final String DECIDE_ANEW = "read the events in the replies before this one, decide what to do now, and call again what you still need";
	/**
	 * Design choice: calls that were sent together are refused one after the other within moments, so after this long it was a new one. It is there for an AI that
	 * always answers faster than {@link Thinking#PAUSE_MS}. Cost: a call from before the news can start an action when one before it has taken longer.
	 */
	static final long LONGEST_MS = 10_000;

	private final LongSupplier clock;
	private final Thinking thinking;
	private T told;
	private long at;

	public JustTold() {
		this(() -> TimeUnit.NANOSECONDS.toMillis(System.nanoTime()));
	}

	/** @param clock the time in milliseconds */
	public JustTold(LongSupplier clock) {
		this.clock = clock;
		thinking = new Thinking(clock);
	}

	/** To be called when a call begins. */
	public void callBegins() {
		if (thinking.begins()) told = null;
	}

	/** To be called when a call has been answered. */
	public void callEnds() {
		thinking.ends();
	}

	/** The AI is told of this now. */
	public void now(T what) {
		told = what;
		at = clock.getAsLong();
	}

	/** What the AI did not know of when it sent the call that runs now, or null. */
	public T unknown() {
		return told == null || clock.getAsLong() - at >= LONGEST_MS ? null : told;
	}

	public void forget() {
		told = null;
	}
}
