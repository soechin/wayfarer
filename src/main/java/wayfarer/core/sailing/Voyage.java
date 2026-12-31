package wayfarer.core.sailing;

import wayfarer.core.nav.Goal;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.List;

/**
 * A way over the water, see {@link Waters}.
 *
 * @param start   where it begins
 * @param corners the corners that it leads over, of which the first is that of the start
 * @param end     what is there at the last one
 * @param shore   the place to get out onto there, or null when that is on the water
 */
public record Voyage(Start start, List<Pos> corners, End end, Pos shore) {
	/**
	 * Where a boat can begin.
	 *
	 * @param corner on which its middle is
	 * @param from   the place to stand from which the player gets into it there, or null when they sit in it already
	 * @param ticks  how long it takes to get to that place
	 */
	public record Start(Pos corner, Pos from, double ticks) {
	}

	public enum End {
		/** The shore from which the player gets to the target the soonest. */
		SHORE,
		/** The target itself, which is on the water. */
		THERE,
		/** Where nobody knows yet how it goes on, because no more is loaded or the search has gone no farther. */
		ONWARD,
		/** Somewhere on the way, because one call goes no farther. */
		PART
	}

	/**
	 * How far one call goes. Derived: goto walks {@link PathFinder#MAX_DISTANCE} blocks in one, in 296 ticks, and a boat goes 118 blocks meanwhile. Design choice:
	 * twice as far as goto, which is about that. Cost: the AI looks around only so often.
	 */
	public static final int FARTHEST = 2 * PathFinder.MAX_DISTANCE;

	/**
	 * The part of it that one call takes, or all of it: up to the first corner that is so far away and nearer to the target than the player was at first, as with a
	 * long walk, see {@link wayfarer.core.going.PartWay}.
	 *
	 * @param most   how many blocks of it the call goes at least before it ends on the way
	 * @param before how far away from the target the player was when the call began
	 */
	public Voyage part(Goal target, double most, double before) {
		double length = 0;
		for (int i = 1; i < corners.size() - 1; i++) {
			length += corners.get(i - 1).distance(corners.get(i));
			if (length >= most && target.distance(corners.get(i)) < before) return new Voyage(start, corners.subList(0, i + 1), End.PART, null);
		}
		return this;
	}

	/** The same for a call that has to end before it gets to the last corner, wherever the boat is then: nobody gets out there, also when a shore is at the end. */
	public Voyage cutShort() {
		return new Voyage(start, corners, End.PART, null);
	}

	public Pos last() {
		return corners.getLast();
	}
}
