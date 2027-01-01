package wayfarer.core.road;

/** How far one call has come whose work is made of many small things, and when it has to end although something is left. */
public class CallProgress {
	private final CallTime time;
	private int failures;

	/** @param time how long the call works */
	public CallProgress(CallTime time) {
		this.time = time;
	}

	/** Counts one more game tick; whether it is the last one there is. */
	public final boolean tick() {
		return time.tick();
	}

	/** Whether there is time for something that takes so many ticks. If not, nothing is begun any more. */
	public final boolean hasTimeFor(int more) {
		return time.hasTimeFor(more);
	}

	/** See {@link CallTime#windUp}. */
	public final void windUp() {
		time.windUp();
	}

	/** See {@link CallTime#windsUp}. */
	public final boolean windsUp() {
		return time.windsUp();
	}

	/** Takes note of something that went wrong which should not have. */
	public final void failed() {
		failures++;
	}

	/** Takes note of something that is done, which makes up for what went wrong before. A walk does not: it only leads to the next try. */
	public final void worked() {
		failures = 0;
	}

	/** Whether one thing after another went wrong. */
	public final boolean isStuck() {
		return failures >= RoadProgress.MAX_FAILURES;
	}
}
