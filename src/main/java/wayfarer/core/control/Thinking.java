package wayfarer.core.control;

import java.util.function.LongSupplier;

/**
 * Tells the calls that the AI has sent together, before it had read any answer to them, from those that come after it has thought. No call says to which
 * others it belongs, so the time in between has to tell it.
 */
final class Thinking {
	/**
	 * Measured: over 1071 answers in games of Claude Code, the AI needed at least 0.88 seconds from the last answer to its next call, and 2.55 in the middle.
	 * Of 3931 calls that it had sent together with others, about 1 in 20 came more than 0.8 seconds after the answer before, because it was still being
	 * written. Cost: those count as if the AI had thought.
	 */
	static final long PAUSE_MS = 800;

	private final LongSupplier clock;
	private int running;
	private long answered;

	/** @param clock the time in milliseconds */
	Thinking(LongSupplier clock) {
		this.clock = clock;
		answered = clock.getAsLong();
	}

	/**
	 * To be called when a call begins.
	 *
	 * @return whether the AI has thought since the last answer
	 */
	boolean begins() {
		return running++ == 0 && clock.getAsLong() - answered >= PAUSE_MS;
	}

	/** To be called when a call has been answered. */
	void ends() {
		running--;
		answered = clock.getAsLong();
	}
}
