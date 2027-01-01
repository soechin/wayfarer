package wayfarer.core.going;

import wayfarer.core.nav.Pos;

import java.util.List;

/** What a player has to do at a place on the way before they can go on from there as over open ground. */
public sealed interface Hurdle {
	/** The place in front of it, where they do it, or the one where they are in the middle of it. */
	Pos from();

	/** A closed door to open. */
	record Shut(Pos from, Door door) implements Hurdle {
	}

	/** A wall that is too high for a jump, with so many blocks to place under the feet. */
	record Wall(Pos from, int blocks) implements Hurdle {
	}

	/** A fire to put out. */
	record Burning(Pos from, Pos fire) implements Hurdle {
	}

	/**
	 * Where there is no room to step aside, so that the player keeps to the places: on a ladder or the like and in a doorway, where the leaf of the open door is
	 * beside them.
	 *
	 * @param steps up to the first place where they can step aside again or have something else to do
	 */
	record Narrow(Pos from, List<Pos> steps) implements Hurdle {
	}

	/**
	 * A way up to the first hurdle, for a player who looks for a new way after each of them, because the mob to which they go has moved meanwhile.
	 *
	 * @param steps the places to step on after the start
	 * @param next  what is at the end of these, or null when that is where the player wants to be
	 */
	record Leg(List<Pos> steps, Hurdle next) {
	}
}
