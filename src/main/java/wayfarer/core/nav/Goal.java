package wayfarer.core.nav;

/**
 * Where a walk should end.
 *
 * @param y the block of the feet, or null for the place at x and z that is reached soonest, whatever its height
 */
public record Goal(int x, Integer y, int z) implements PathFinder.Target {
	/** The place {@code p} and no other. */
	public static Goal at(Pos p) {
		return new Goal(p.x(), p.y(), p.z());
	}

	/** About how many steps it is from {@code p}: the fewest {@link Pos#steps}, although a drop can be deeper; without a height, only those to the sides. */
	public int steps(Pos p) {
		return p.steps(new Pos(x, y == null ? p.y() : y, z));
	}

	@Override
	public boolean reachedAt(Pos p) {
		return p.x() == x && p.z() == z && (y == null || p.y() == y);
	}

	/** {@inheritDoc} In a straight line; without a height, only horizontally. */
	@Override
	public double distance(Pos p) {
		double horizontal = Math.hypot(p.x() - x, p.z() - z);
		return y == null ? horizontal : Math.hypot(horizontal, p.y() - y);
	}

	/**
	 * A move that covers a block horizontally costs at least one block of walking, and one straight up or down covers none, so this never overestimates.
	 */
	@Override
	public double estimate(Pos p) {
		return (Math.abs(x - p.x()) + Math.abs(z - p.z())) * Moves.ticks(0);
	}

	/** {@inheritDoc} Seen from above: the distance times the length of the line, which is a whole number. */
	@Override
	public double aside(Pos start, Pos p) {
		return Math.abs((x - start.x()) * (p.z() - start.z()) - (z - start.z()) * (p.x() - start.x()));
	}
}
