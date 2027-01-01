package wayfarer.core.road;

/** The time that one call has for its work, in game ticks: until when something new is begun, and until when all has to be over. */
public final class CallTime {
	private final int work;
	private final int max;
	private int ticks;
	private boolean late;
	private boolean windsUp;

	/**
	 * @param work after so many nothing new is begun
	 * @param max  what is still going on after so many is stopped
	 */
	public CallTime(int work, int max) {
		this.work = work;
		this.max = max;
	}

	/** Counts one more game tick; whether it is the last one there is. */
	public boolean tick() {
		return ++ticks >= max;
	}

	/** How many have passed. */
	public int ticks() {
		return ticks;
	}

	/** From now on nothing new is begun, because something has happened that the AI decides about first. */
	public void windUp() {
		late = true;
		windsUp = true;
	}

	/** Whether it ends for that reason. */
	public boolean windsUp() {
		return windsUp;
	}

	/** Whether there is time to begin something that takes so many ticks. If not, nothing is begun any more. */
	public boolean hasTimeFor(int more) {
		late |= ticks >= work || ticks + more > max;
		return !late;
	}
}
