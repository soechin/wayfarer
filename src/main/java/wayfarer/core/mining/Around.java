package wayfarer.core.mining;

import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.function.Predicate;

/**
 * What a walk looks for that ends wherever the player gets at something: the first place found that {@code fits}.
 *
 * @param middle where to look for such a place
 * @param within how far from there it can be, seen from above, which only says where to look first
 */
public record Around(Pos middle, double within, Predicate<Pos> fits) implements PathFinder.Target {
	@Override
	public boolean reachedAt(Pos p) {
		return fits.test(p);
	}

	@Override
	public double distance(Pos p) {
		return Math.hypot(aside(p), p.y() - middle.y());
	}

	/** Every move covers one block to a side, so this is no more than what is left of the way. */
	@Override
	public double estimate(Pos p) {
		return Math.max(0, aside(p) - within) * Moves.ticks(0);
	}

	private double aside(Pos p) {
		return Math.hypot(p.x() - middle.x(), p.z() - middle.z());
	}
}
