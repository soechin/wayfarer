package wayfarer.core.control;

/** How long an action, such as breaking a block, waits for what is in the way or for the server before it gives up, in game ticks. */
public final class WaitLimits {
	/** Vanilla: 20 game ticks are one second ({@code SharedConstants.TICKS_PER_SECOND}). */
	public static final int SECOND = 20;
	/**
	 * Design choice: how long the player waits for the server to show what came of something they did, before they take it that nothing did. An
	 * answer takes one round trip, estimated and not measured to be well below a second on a server that can be played on.
	 */
	public static final int REACTION = SECOND;
	/**
	 * Design choice: long enough for a mob to walk past in front of the block or for the player to look into the inventory.
	 * Cost: the AI waits this long to hear that something stays in the way.
	 */
	public static final int BLOCKED = 3 * SECOND;
	/**
	 * Design choice: an answer takes one round trip, estimated well below a second on a server that can be played on. Cost:
	 * when the connection is lost, the AI waits this long.
	 */
	public static final int UNCONFIRMED = 5 * SECOND;
	/**
	 * Derived: vanilla lets the player into a world after 30 seconds, whether it has loaded or not
	 * ({@code LevelLoadTracker.CLIENT_WAIT_TIMEOUT_MS}), and one second more leaves room for that. Only a server that never sends the
	 * world takes longer.
	 */
	public static final int LOADING = 31 * SECOND;
	/**
	 * Design choice: how long a call that walks waits for a player in the air to come down before it begins. In this time they fall about 100 blocks
	 * (derived as in {@code Body.fallTicks}), and few falls are longer. Cost: one who does not come down by then, such as one who flies or falls slowly,
	 * hears only then that there is no way.
	 */
	public static final int COMING_DOWN = 3 * SECOND;
	/**
	 * The longest that a call may take, after {@link #COMING_DOWN}. Derived: the reply has to come before the AI gives up waiting for it, which it does
	 * after 155 seconds when {@code bin/wayfarer-claude} has started it, and a busy game may take 5 of them to begin the call and 5 to end it ({@code
	 * ClientThread.TIMEOUT_MS}). Cost: what takes longer needs several calls.
	 */
	public static final int LONGEST_CALL = 140 * SECOND;

	/**
	 * Design choice: how long to wait for a player in the air to land, such as one pushed off a step, before looking at the world: they
	 * are in no place to stand then, and dig five times slower (vanilla {@code Player.getDestroySpeed}). To fall 3 blocks takes 9 ticks
	 * ({@code Body.fallTicks}). Cost: the answer to one who cannot land comes this much later.
	 */
	public static final int LANDING = SECOND;

	private WaitLimits() {
	}
}
