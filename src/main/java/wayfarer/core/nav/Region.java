package wayfarer.core.nav;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The places that a player can walk to from where they stand.
 *
 * @param ticks how long the way to each takes, the nearest first
 * @param whole whether these are all, rather than only the nearest
 */
public record Region(Map<Pos, Double> ticks, boolean whole) {
	/** Fits any place, so that the search takes note of all of them and never ends at one. */
	private record All(Map<Pos, Double> ticks) implements PathFinder.Target {
		@Override
		public boolean reachedAt(Pos p, double ticks) {
			this.ticks.put(p, ticks);
			return reachedAt(p);
		}

		@Override
		public boolean reachedAt(Pos p) {
			return false;
		}

		@Override
		public double distance(Pos p) {
			return 0;
		}

		@Override
		public double estimate(Pos p) {
			return 0;
		}
	}

	/**
	 * Those around {@code start}, where the player stands; none when nobody can stand there.
	 *
	 * @param most how many to look at, at most {@link PathFinder#MAX_VISITED}
	 */
	public static Region around(Grid grid, Pos start, int most) {
		Map<Pos, Double> ticks = new LinkedHashMap<>();
		PathFinder.Result end = PathFinder.search(grid, start, new All(ticks), most);
		return new Region(Collections.unmodifiableMap(ticks), end.failure() != PathFinder.Failure.TOO_FAR_TO_SEARCH);
	}

	public boolean has(Pos place) {
		return ticks.containsKey(place);
	}
}
