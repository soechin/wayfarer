package wayfarer.core.marks;

/** Keeps a mark for a while that would be gone again before the player has noticed it, such as that of a block which breaks at once. */
public final class Lingering<T> {
	/** Design choice: three quarters of a second. Cost: a frame may stay for so long around a place where nothing happens any more. */
	static final int LEAST_TICKS = 15;

	private T last;
	private boolean over = true;
	/** For how many ticks {@link #last} and what came right before it have been shown. */
	private int shown;

	/**
	 * What to show in this game tick.
	 *
	 * @param now what there is to show, or null
	 */
	public T show(T now) {
		if (now != null) {
			if (over) shown = 0;
			last = now;
		}
		over = now == null;
		if (over && shown >= LEAST_TICKS) last = null;
		shown++;
		return last;
	}

	/** Shows nothing until there is something new. */
	public void clear() {
		last = null;
	}
}
