package wayfarer.core.nav;

import java.util.List;

/**
 * How far a walk or a road has come and where it goes next, for the player who watches.
 *
 * @param ahead    the step reached last and all that come after it, in this order; on a road only those that are known and can be walked to now
 * @param goal     where it ends
 * @param done     how many steps have been reached, or for a road, how many steps it is nearer to its goal than at first
 * @param all      how many steps there are, or for a road, how far away the goal was at first
 * @param sprinted the index in {@code ahead} of the step to which the player sprints now, or 0 when they walk
 */
public record Way(List<Spot> ahead, Spot goal, int done, int all, int sprinted) {
	/** For a player who does not sprint. */
	public Way(List<Spot> ahead, Spot goal, int done, int all) {
		this(ahead, goal, done, all, 0);
	}

	/** The middle of a place to stand, at the height of the feet. */
	public record Spot(double x, double y, double z) {
		/** Where a player in {@code place} stands. Without a floor, that is where a full block would hold them up. */
		public static Spot of(Grid grid, Pos place) {
			double height = grid.floor(place);
			return new Spot(place.x() + 0.5, Double.isNaN(height) ? place.y() : height, place.z() + 0.5);
		}
	}

	/** The same for a player who does not sprint where there is room for it. */
	public Way walked() {
		return new Way(ahead, goal, done, all);
	}

	/** Such as {@code 14/25}. */
	public String progress() {
		return done + "/" + all;
	}
}
