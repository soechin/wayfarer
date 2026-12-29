package wayfarer.core.shooting;

/**
 * Where to look so that an arrow gets to a point. Adapted from {@code Ballistics} of blockagent.
 *
 * @param yaw   in degrees
 * @param pitch the same up and down, where up is less than 0
 * @param ticks in how many game ticks the arrow is there
 */
public record Aim(double yaw, double pitch, int ticks) {
	/**
	 * Design choice: how far away the player shoots at something, in blocks. Vanilla: as far as a ghast shoots at them ({@code
	 * Ghast.GhastShootFireballGoal}), which is the farthest of all mobs, and derived: farther than from the middle of the island in the end to the crystal on the
	 * highest pillar (43 blocks to the side and 38 up). Cost: derived from how arrows stray
	 * ({@code Projectile.getMovementToShoot}), one of five misses something as wide as a player that far away.
	 */
	public static final double FARTHEST = 64;
	/** The steepest way up or down. Straight up, an arrow would never get anywhere. */
	private static final double STEEPEST = 89.9;
	/** Derived: that often halved, 180 degrees are less than what the game can tell apart. */
	private static final int HALVINGS = 40;
	/** Longer than an arrow needs for {@link #FARTHEST} on the flattest way. */
	private static final int MOST_TICKS = 200;
	/** Design choice: at what is right above or below, the player shoots so far beside its middle. Cost: at something narrower than that they miss. */
	private static final double BESIDE = 0.2;

	/** Where an arrow is when it has come so far to the side. */
	private record Arrival(double y, int ticks) {
		static final Arrival NEVER = new Arrival(Double.NEGATIVE_INFINITY, MOST_TICKS);
	}

	/**
	 * The flattest way to a point, or null when no arrow gets that far. Water on the way is left out.
	 *
	 * @param x how far it is from where the arrow begins
	 */
	public static Aim at(double x, double y, double z) {
		double far = Math.max(BESIDE, Math.hypot(x, z));
		double best = highest(far);
		if (arrival(far, best).y() < y) return null;
		double low = -STEEPEST;
		double high = best;
		for (int i = 0; i < HALVINGS; i++) {
			double middle = (low + high) / 2;
			if (arrival(far, middle).y() < y) low = middle;
			else high = middle;
		}
		return new Aim(Math.toDegrees(Math.atan2(-x, z)), -high, arrival(far, high).ticks());
	}

	/** How steeply up an arrow has to begin to get the highest when it has come so far to the side. */
	private static double highest(double far) {
		double low = -STEEPEST;
		double high = STEEPEST;
		for (int i = 0; i < HALVINGS; i++) {
			double third = (high - low) / 3;
			if (arrival(far, low + third).y() < arrival(far, high - third).y()) low += third;
			else high -= third;
		}
		return high;
	}

	private static Arrival arrival(double far, double up) {
		Flight arrow = Flight.loosed(0, 0, 0, 0, -up);
		for (int t = 1; t <= MOST_TICKS; t++) {
			Flight next = arrow.next(false);
			if (next.z() >= far) return new Arrival(arrow.y() + arrow.vy() * (far - arrow.z()) / arrow.vz(), t);
			arrow = next;
		}
		return Arrival.NEVER;
	}
}
