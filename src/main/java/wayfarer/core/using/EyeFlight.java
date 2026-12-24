package wayfarer.core.using;

import wayfarer.core.observe.Compass;
import wayfarer.core.result.Kv;

/**
 * What the way of an ender eye that was thrown tells of the nearest stronghold. Vanilla ({@code EyeOfEnder.signalTo}): the eye flies in a
 * straight line toward where the stronghold begins. When that is more than 12 blocks away to the side, the eye rises and stops 12 blocks
 * from the player. Otherwise it goes on to the place itself, always at y=0, so the eye of a player above that dives.
 *
 * @param from  where it was seen first
 * @param to    where it was seen last
 * @param ended whether it has flown to the end, and not only up to now
 */
public record EyeFlight(Point from, Point to, boolean ended) {
	/** A place in the world, not rounded to blocks. */
	public record Point(double x, double y, double z) {
	}

	/** Vanilla: how far out and up an eye stops when the stronghold is farther away ({@code EyeOfEnder.TOO_FAR_DISTANCE}, {@code TOO_FAR_SIGNAL_HEIGHT}). */
	static final double FAR_OUT = 12;
	private static final double FAR_UP = 8;
	/**
	 * Design choice: an eye that has stopped this much nearer, or higher or lower, has gone to the stronghold itself. Derived: it takes 15 ticks
	 * for the first 3 blocks to the side, in which it rises by 1.5, so on a connection that lags it may be seen that late. From deep below
	 * y=0 it rises by up to 10.7 blocks. Cost: from about 6 to 10 blocks below y=0, it looks like any other eye when the stronghold begins
	 * 9 to 12 blocks away. The direction is right then, too.
	 */
	private static final double NEARER = 3;
	private static final double HIGHER_OR_LOWER = 2;
	/**
	 * Design choice: an eye that has flown this far shows the direction. Derived: the client knows its place to 1/4096 of a block (vanilla
	 * {@code VecDeltaCodec}), which is less than a tenth of a degree then. Cost: nothing is known in its first 9 ticks.
	 */
	private static final double CLEAR = 1;
	/**
	 * Design choice: how far away the point is that shows the direction. Far enough that rounding it to a block does not matter, and near enough
	 * not to be past the nearest strongholds, seen from the middle of the world. Derived: those are 88 to 168 chunks from there, 1408 to
	 * 2688 blocks (vanilla {@code ChunkGeneratorStructureState.generateRingPositions}). Cost: from elsewhere it can be past one, so the
	 * AI has to throw again on the way.
	 */
	public static final int AHEAD = 1000;

	/** Whether it has flown far enough to tell anything. */
	public boolean clear() {
		return Math.hypot(out(), up()) >= CLEAR;
	}

	/** Whether the stronghold begins at most 12 blocks away to the side. Derived: only then does the eye rise faster than it flies to the side. */
	public boolean near() {
		return up() < 0 || out() < up() || ended && (out() < FAR_OUT - NEARER || Math.abs(up() - FAR_UP) > HIGHER_OR_LOWER);
	}

	/** Adds to the reply where the stronghold is, when it is near. */
	void tellPlace(Kv reply) {
		reply.put("near", true).put("stronghold", Math.round(to.x) + "," + Math.round(to.z));
	}

	/**
	 * Adds to the reply the way to a stronghold that is not near.
	 *
	 * @param stronghold the {@code x} and {@code z} where it begins, or null when that is not known
	 * @param height     the {@code y} of the point on the way that is told then
	 */
	void tellWay(Kv reply, String stronghold, int height) {
		reply.put("dir", Compass.toward(to.x - from.x, to.z - from.z)).put("stronghold", stronghold);
		if (stronghold != null) return;
		double scale = AHEAD / out();
		reply.put("toward", Math.round(from.x + (to.x - from.x) * scale) + "," + height + "," + Math.round(from.z + (to.z - from.z) * scale));
	}

	/** How far it has flown to the side. */
	double out() {
		return Math.hypot(to.x - from.x, to.z - from.z);
	}

	private double up() {
		return to.y - from.y;
	}
}
