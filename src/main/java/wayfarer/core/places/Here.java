package wayfarer.core.places;

import wayfarer.core.nav.Pos;

/**
 * Where the AI asks, and when.
 *
 * @param dimension the id of the one in which the player is
 * @param pos       the block of their feet
 * @param now       the game time, in ticks
 */
public record Here(String dimension, Pos pos, long now) {
	boolean isIn(String dimension) {
		return this.dimension.equals(dimension);
	}
}
