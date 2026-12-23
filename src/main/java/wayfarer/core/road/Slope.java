package wayfarer.core.road;

import wayfarer.core.nav.Pos;

/**
 * Keeps a long road near the height that it should have: that of the straight slope to the target. Each search looks only a little
 * way ahead, so without this nothing brings back a road that climbs a mountain on the way.
 */
final class Slope {
	/**
	 * Design choice: a road may be this many blocks above or below the slope at no cost, and each step counts {@link #TICKS} more for
	 * every block beyond. Measured outside the game on saved terrain, with an experiment that could also place blocks: a road of
	 * 350 blocks in the Nether climbs to 83 instead of 117. Cost: somewhat more digging, 11 instead of 5 blocks for a road on the surface.
	 */
	private static final int FREE = 4;
	/** See {@link #FREE}. */
	private static final int TICKS = 2;
	/** Design choice: a steeper way than 1 block up or down in this many steps has to wind, so a straight slope means nothing for it. */
	private static final int STEEPEST = 2;

	private final Pos from;
	private final Pos to;

	/** @param from where the player set out, which is not where a later search begins */
	Slope(Pos from, Pos to) {
		this.from = from;
		this.to = to;
	}

	/** What a step to {@code pos} counts for more. */
	double ticks(Pos pos) {
		int all = from.stepsToColumn(to);
		int up = to.y() - from.y();
		// A player who set out at the target itself, and was pushed away from it, is on no slope either.
		if (all == 0 || all < STEEPEST * Math.abs(up)) return 0;
		double left = Math.min(1, (double) pos.stepsToColumn(to) / all);
		double off = Math.abs(pos.y() - (to.y() - up * left));
		return Math.max(0, off - FREE) * TICKS;
	}
}
