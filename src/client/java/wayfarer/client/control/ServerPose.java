package wayfarer.client.control;

/** Whether the server has the player as the client does, which can be some ticks ahead. Mixed into {@code LocalPlayer}. */
public interface ServerPose {
	/**
	 * Whether the pose that the server last told is the one that the player got in their last tick, such as the one of a player who sneaks.
	 * The height of the eyes goes with it.
	 */
	boolean wayfarer$inPose();
}
