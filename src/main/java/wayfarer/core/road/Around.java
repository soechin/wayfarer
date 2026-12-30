package wayfarer.core.road;

import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * What a walk looks for that ends wherever the player gets at something: the first place found that {@code fits}.
 *
 * @param middles where to look for such a place: around any of these
 * @param within  how far from there it can be, seen from above, which only says where to look first
 */
public record Around(List<Pos> middles, double within, Predicate<Pos> fits) implements PathFinder.Target {
	public Around(Pos middle, double within, Predicate<Pos> fits) {
		this(List.of(middle), within, fits);
	}

	@Override
	public boolean reachedAt(Pos p) {
		return fits.test(p);
	}

	@Override
	public double distance(Pos p) {
		return nearest(middle -> Math.hypot(fromAbove(p, middle), p.y() - middle.y()));
	}

	/** Every move covers one block to a side, so this is no more than what is left of the way. */
	@Override
	public double estimate(Pos p) {
		return Math.max(0, nearest(middle -> fromAbove(p, middle)) - within) * Moves.ticks(0);
	}

	private double nearest(ToDoubleFunction<Pos> far) {
		return middles.stream().mapToDouble(far).min().orElseThrow();
	}

	private static double fromAbove(Pos p, Pos middle) {
		return Math.hypot(p.x() - middle.x(), p.z() - middle.z());
	}
}
