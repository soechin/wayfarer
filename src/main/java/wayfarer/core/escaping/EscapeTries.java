package wayfarer.core.escaping;

/**
 * When a player in lava looks for a way out: at once after they got into it, and after trying in vain not for a while. Who stays at the surface
 * meanwhile bobs up into the air for 1 to 3 ticks, about once a second (measured). That does not get them out, so it does not end the wait.
 */
public final class EscapeTries {
	private final int leftAlone;
	/** Whether the player has begun to get out, and it is still open whether they got out. */
	private boolean tried;
	/** The game time from which on they look again. */
	private long next;

	/** @param leftAlone how many ticks after trying in vain the player does not look again */
	public EscapeTries(int leftAlone) {
		this.leftAlone = leftAlone;
	}

	/**
	 * There is no lava to get out of now.
	 *
	 * @param inTheAir whether nothing holds the player, so that they can come down into the same lava again
	 */
	public void out(boolean inTheAir) {
		tried = false;
		if (!inTheAir) next = 0;
	}

	/** Whether a player who is in lava, and does not get out of it yet, looks for a way now. */
	public boolean looks(long now) {
		if (tried) next = now + leftAlone;
		tried = false;
		return now >= next;
	}

	/** The player begins to get out. */
	public void begin() {
		tried = true;
	}

	/** They have looked, and there is no way. */
	public void inVain(long now) {
		next = now + leftAlone;
	}
}
