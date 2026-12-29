package wayfarer.core.control;

/**
 * Where the camera looks when the player turns it with the mouse while an action moves them. They go on facing what the action needs, and the camera comes back
 * to that a while after the last movement of the mouse. Angles are as Minecraft counts them.
 */
public final class FreeLook {
	/**
	 * Design choice: how long the camera stays after the last movement of the mouse, as in blockagent ({@code Control.LOOK_AROUND_MS}). Long enough to look
	 * at something without moving the mouse. Cost: for so long the player does not see where they go.
	 */
	static final int STAYS = 3 * WaitLimits.SECOND;

	private float yaw;
	private float pitch;
	private int left;
	private boolean free;

	/**
	 * The mouse has turned the camera to there.
	 *
	 * @param alone whether the player has stayed as they were, and not turned with it
	 */
	public void turned(float yaw, float pitch, boolean alone) {
		this.yaw = yaw;
		this.pitch = pitch;
		left = STAYS;
		free = alone;
	}

	/**
	 * A game tick has passed. An action that begins right after the mouse has moved does not take the camera away either.
	 *
	 * @param acting whether an action moves the player
	 * @return whether the player has to turn to where the camera looks, because the action has ended and the mouse turns them again
	 */
	public boolean tick(boolean acting) {
		boolean follows = free && !acting;
		left = Math.max(0, left - 1);
		free = acting && left > 0;
		return follows;
	}

	/** Whether the camera looks there now, and not where the player does. */
	public boolean isFree() {
		return free;
	}

	public float yaw() {
		return yaw;
	}

	public float pitch() {
		return pitch;
	}
}
