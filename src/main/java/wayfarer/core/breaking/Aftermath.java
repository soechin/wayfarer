package wayfarer.core.breaking;

/** When nothing more happens because of a block that is gone or has changed: what comes off or down with it has done so, and the player has landed. */
public final class Aftermath {
	private int ticks;
	/** How many ticks there was nothing more to come. */
	private int quiet;

	/** Whether {@link #over} was asked, so the block is gone or has changed. */
	public boolean begun() {
		return ticks > 0;
	}

	/**
	 * To be asked in every tick from then on.
	 *
	 * @param moreToCome whether something else still breaks because of the block
	 * @param falling    whether the player still falls because of it
	 */
	public boolean over(boolean moreToCome, boolean falling) {
		ticks++;
		quiet = moreToCome ? 0 : quiet + 1;
		return ticks > Drops.MAX_TICKS || !falling && quiet > Drops.NOTHING_TICKS;
	}
}
