package wayfarer.core.using;

import wayfarer.core.observe.Compass;
import wayfarer.core.result.Kv;

/**
 * What the way of an ender eye that was thrown tells of the nearest stronghold. Vanilla ({@code EyeOfEnder.signalTo}): the eye flies in a
 * straight line toward where the stronghold begins. When that is more than 12 blocks away to the side, the eye rises and stops 12 blocks
 * from the player. Otherwise it goes on to the place itself, always at y=0, so the eye of a player above that dives, and that of one below
 * it rises.
 *
 * @param from  where it was seen first
 * @param to    where it was seen last
 * @param ended whether it has flown to the end, and not only up to now
 */
public record EyeFlight(Point from, Point to, boolean ended) {
	/** A place in the world, not rounded to blocks. */
	public record Point(double x, double y, double z) {
	}

	/** Vanilla: how far out an eye stops when the stronghold is farther away ({@code EyeOfEnder.TOO_FAR_DISTANCE}). */
	public static final double FAR_OUT = 12;
	/**
	 * Derived: only an eye that begins below this height can rise to a stronghold that is near. Vanilla: such an eye goes to y=0. One that begins
	 * less than a block above swings around that height, and can be a little higher than it was at first.
	 */
	private static final double LOW = 1;
	/**
	 * Design choice: a corner of a chunk that is this near to the way of the eye is on it. Derived: the client knows both ends of the way to
	 * 1/4096 of a block, so after the first block of the flight a corner 12 blocks away is seen at most 0.005 beside it. Cost: of 1000 eyes
	 * that are thrown below y=0 far from any stronghold, one passes a corner this near and is taken for one that is near.
	 */
	private static final double ON_THE_WAY = 0.01;
	/**
	 * Design choice: an eye that has flown this far shows the direction. Derived: the client knows its place to 1/4096 of a block (vanilla
	 * {@code VecDeltaCodec}), which is less than a tenth of a degree then. Cost: nothing is known in its first 9 ticks.
	 */
	private static final double CLEAR = 1;
	/**
	 * Design choice: how far away the point is that shows the direction. Far enough that rounding it to a block does not matter, and near enough
	 * not to be past the nearest strongholds, seen from the middle of the world. Derived: those are about 1250 to 2850 blocks from
	 * there. Vanilla ({@code ChunkGeneratorStructureState.generateRingPositions}): a ring 88 to 168 chunks away, 1408 to 2688 blocks, from
	 * which each is moved to a fitting biome by up to 112 blocks along each axis, 158 in a straight line. Cost: from elsewhere it can be past
	 * one, so the AI has to throw again on the way.
	 */
	public static final int AHEAD = 1000;
	/**
	 * Design choice: how far to the side of the way of an eye the next one is to be thrown. Derived ({@link EyeCrossing}): the place where two ways cross is
	 * exact enough up to 3100 blocks from there, farther than the nearest strongholds are from the middle of the world. Cost: one that is near takes a longer
	 * walk than it needs, and one that is farther away a third eye.
	 */
	public static final int ASIDE = 200;

	/** Whether it has flown far enough to tell anything. */
	public boolean clear() {
		return Math.hypot(out(), up()) >= CLEAR;
	}

	/**
	 * Whether the stronghold begins at most 12 blocks away to the side. Derived: only then does the eye sink, or rise faster than it flies to
	 * the side. From below y=0, it flies to one that begins 6 to 12 blocks away as to any other, but a corner of a chunk is on its way. Cost:
	 * where a data pack lets strongholds begin elsewhere, such a one is not taken for near.
	 */
	public boolean near() {
		return up() < 0 || out() < up() || from.y < LOW && corner() != null;
	}

	/** Adds to the reply where the stronghold is, when it is near. Where a data pack lets it begin elsewhere, only the end of the flight tells the place. */
	void tellPlace(Kv reply) {
		String place = ended ? Math.round(to.x) + "," + Math.round(to.z) : corner();
		reply.put("near", true).put("dir", place == null ? direction() : null).put("stronghold", place);
	}

	/**
	 * Adds to the reply the way to a stronghold that is not near, and when the place is not known, one to the right of the way from where the next eye tells it.
	 *
	 * @param stronghold the {@code x} and {@code z} where it begins, or null when that is not known
	 * @param height     the {@code y} of the point on the way that is told then
	 */
	void tellWay(Kv reply, String stronghold, int height) {
		reply.put("dir", direction()).put("stronghold", stronghold);
		if (stronghold != null) return;
		double scale = AHEAD / out();
		double aside = ASIDE / out();
		reply.put("toward", Math.round(from.x + (to.x - from.x) * scale) + "," + height + "," + Math.round(from.z + (to.z - from.z) * scale))
			.put("side", Math.round(from.x - (to.z - from.z) * aside) + "," + Math.round(from.z + (to.x - from.x) * aside));
	}

	/** The {@code x} and {@code z} of the corner of a chunk that the eye flies to when the stronghold is near, or null. No other one is so near on the same side. */
	private String corner() {
		long west = (long) Math.floor(from.x / EyeCrossing.CHUNK) * EyeCrossing.CHUNK;
		long north = (long) Math.floor(from.z / EyeCrossing.CHUNK) * EyeCrossing.CHUNK;
		for (long x = west; x <= west + EyeCrossing.CHUNK; x += EyeCrossing.CHUNK) {
			for (long z = north; z <= north + EyeCrossing.CHUNK; z += EyeCrossing.CHUNK) {
				if (Math.hypot(x - from.x, z - from.z) <= FAR_OUT && beside(x, z) <= ON_THE_WAY) return x + "," + z;
			}
		}
		return null;
	}

	/** How far a place is from the line on which the eye flies, which begins at {@link #from}. */
	private double beside(double x, double z) {
		double flownX = to.x - from.x;
		double flownZ = to.z - from.z;
		// An eye right above the place has not flown to the side at all, and nothing may be divided by zero.
		double along = Math.max(0, (x - from.x) * flownX + (z - from.z) * flownZ) / Math.max(out() * out(), Double.MIN_NORMAL);
		return Math.hypot(x - from.x - flownX * along, z - from.z - flownZ * along);
	}

	private String direction() {
		return Compass.toward(to.x - from.x, to.z - from.z);
	}

	/** How far it has flown to the side. */
	double out() {
		return Math.hypot(to.x - from.x, to.z - from.z);
	}

	private double up() {
		return to.y - from.y;
	}
}
