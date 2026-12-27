package wayfarer.core.nav;

import java.util.List;

/**
 * Where a player gets to from one place with one move. It follows from the blocks around that place alone, see {@link #reads}.
 *
 * @param danger how many times as long these moves count, see {@link Danger}
 */
public record Steps(double danger, List<Moves.Move> moves) {
	/** Derived: a move goes one block to a side, and so far around a place reaches {@link Danger}. */
	private static final int ASIDE = 1;
	/** Derived: at most, from less than a block above the place, the feet get to the next block and one more, and the body needs room above that. */
	private static final int ABOVE = 1 + Body.CLIMB + (int) Math.ceil(Body.HEIGHT);
	/** Derived: the place that is one block and a part of one farther down than the deepest fall, and the block below it. */
	private static final int BELOW = 2;

	static Steps of(Grid grid, Pos from) {
		// Whoever swims goes the shortest way: they do not slip, and in lava every detour hurts more than what is beside it.
		return grid.swims(from) ? new Steps(1, Swim.from(grid, from)) : new Steps(Danger.factor(grid, from), Moves.from(grid, from));
	}

	/** Whether what is to be known of the steps from a place can depend on one of the blocks between these two corners. */
	static boolean reads(Grid grid, Pos from, Pos low, Pos high) {
		return from.x() >= low.x() - ASIDE && from.x() <= high.x() + ASIDE && from.z() >= low.z() - ASIDE && from.z() <= high.z() + ASIDE
			&& from.y() >= low.y() - ABOVE - grid.mostLift() && from.y() <= high.y() + BELOW + grid.mostDrop();
	}
}
