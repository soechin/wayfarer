package wayfarer.core.road;

import wayfarer.core.nav.Pos;

/**
 * The way to a target, and all that is remembered of it from one search to the next.
 *
 * @param origin  where the player set out
 * @param closest the fewest steps that were {@link #left} so far. Without it, a detour would lead back into the dead end that it
 *                goes around, because that is nearer to the target.
 */
public record Trip(Pos origin, Pos target, int closest) {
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
}
