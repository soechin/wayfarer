package wayfarer.core.road;

import wayfarer.core.nav.Moves;
import wayfarer.core.nav.Pos;

/**
 * The way to a target, and all that is remembered of it from one search to the next.
 *
 * @param origin  where the player set out
 * @param closest the fewest steps that were {@link #left} so far. Without it, a detour would lead back into the dead end that it
 *                goes around, because that is nearer to the target.
 */
public record Trip(Pos origin, Pos target, int closest) {
	/**
	 * Design choice: what is left to do counts double, which is more than anybody can be sure of. Measured with {@link RoadSearch}: a third fewer
	 * places to look at. Cost: the road is not always the cheapest one; of each kind of road, the middle one took up to 6% longer.
	 */
	static final int EAGER = 2;
	private static final double WALK = Moves.ticks(0);
	/** What a step up or down takes longer than one on the same height. */
	private static final double UP = Moves.ticks(1) - WALK;
	private static final double DOWN = Moves.ticks(-1) - WALK;

	static Trip begin(Pos origin, Pos target) {
		return new Trip(origin, target, Integer.MAX_VALUE).at(origin);
	}

	/** The same trip once the player has got to {@code place}. */
	Trip at(Pos place) {
		return new Trip(origin, target, Math.min(closest, left(place)));
	}

	/** Derived: the fewest steps from {@code place} to the target, as each goes one block to a side and at most one up or down. */
	public int left(Pos place) {
		return Math.max(place.stepsToColumn(target), Math.abs(target.y() - place.y()));
	}

	/** For how many ticks it counts to get from {@code place} to the target, while nobody knows yet what there is to dig and to place. */
	public double ticksLeft(Pos place) {
		int up = target.y() - place.y();
		return EAGER * (left(place) * WALK + Math.max(up, 0) * UP + Math.max(-up, 0) * DOWN);
	}
}
