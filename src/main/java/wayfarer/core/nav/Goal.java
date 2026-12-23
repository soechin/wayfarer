package wayfarer.core.nav;

/**
 * Where a walk should end.
 *
 * @param y the block of the feet, or null for the place at x and z that is reached soonest, whatever its height
 */
public record Goal(int x, Integer y, int z) {
	/** The place {@code p} and no other. */
	public static Goal at(Pos p) {
		return new Goal(p.x(), p.y(), p.z());
	}

	boolean reachedAt(Pos p) {
		return p.x() == x && p.z() == z && (y == null || p.y() == y);
	}

	/** In a straight line; without a height, only horizontally. */
	public double distance(Pos p) {
		double horizontal = Math.hypot(p.x() - x, p.z() - z);
		return y == null ? horizontal : Math.hypot(horizontal, p.y() - y);
	}
}
