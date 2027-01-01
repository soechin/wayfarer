package wayfarer.core.road;

import wayfarer.core.nav.Pos;

/**
 * A block in the room for the body at a target that a road does not dig, so that none can end there.
 *
 * @param why {@link Obstacle#UNBREAKABLE} or {@link Obstacle#NOT_NATURAL}
 */
public record KeptBlock(Pos pos, Obstacle why) {
	/** The lowest one at that target, or null. What is not loaded is not known yet, and water and lava can be gone by the time that somebody gets there. */
	public static KeptBlock at(Ground ground, Pos target) {
		return new Digging(ground).kept(target);
	}
}
