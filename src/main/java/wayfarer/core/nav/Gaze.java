package wayfarer.core.nav;

/** How far up or down a player looks who walks: along the way. To which side they look is up to the {@link Follower}. */
public final class Gaze {
	/** Design choice: along so many steps, as far as a straight way goes, see {@link Walker#AHEAD}. Cost: a single step up or down moves the look a little. */
	private static final int AHEAD = Walker.AHEAD;
	/**
	 * Design choice: how many degrees the look turns up or down in a tick. Where digging and walking take turns, a faster one would swing between the block and
	 * the way. Cost: whoever has looked straight down looks ahead only after 18 ticks, about 4 blocks.
	 */
	private static final float TURN = 5;

	private Gaze() {
	}

	/**
	 * Where to look in the next tick.
	 *
	 * @param now where the player looks, as Minecraft counts it: 90 is straight down, and -90 straight up
	 */
	public static float pitch(Way way, float now) {
		int last = Math.min(AHEAD, way.ahead().size() - 1);
		double rise = way.ahead().get(last).y() - way.ahead().getFirst().y();
		// Near the end of the way it goes on as if on level ground, so that the player looks ahead when they arrive.
		float along = (float) -Math.toDegrees(Math.atan2(rise, AHEAD));
		return now + Math.clamp(along - now, -TURN, TURN);
	}
}
