package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Where a player gets to from one place with one move. It follows from the blocks around that place alone, see {@link #reads}.
 *
 * @param danger how many times as long these moves count, see {@link Danger}
 */
public record Steps(double danger, List<Moves.Move> moves) {
	/** Derived: a move goes one block to a side, and so far around a place reaches {@link Danger}. */
	static final int ASIDE = 1;
	/** Derived: at most, from less than a block above the place, the feet get to the next block and one more, and the body needs room above that. */
	private static final int ABOVE = 1 + Body.CLIMB + (int) Math.ceil(Body.HEIGHT);
	static Steps of(Grid grid, Pos from) {
		// Whoever swims goes the shortest way: they do not slip, and in lava every detour hurts more than what is beside it.
		return grid.swims(from) ? new Steps(1, allowed(grid, from, Swim.from(grid, from))) : new Steps(Danger.factor(grid, from), allowed(grid, from, Moves.from(grid, from)));
	}

	/** Those of the moves that the player takes, which do not lead into dragon's breath. */
	private static List<Moves.Move> allowed(Grid grid, Pos from, List<Moves.Move> moves) {
		Fumes breath = grid.breath();
		return moves.stream().filter(move -> grid.allows(from, move.to()) && (breath == Fumes.NONE || !breath.bar(from, move.to()))).toList();
	}

	/** These, and one more that leads farther than to a neighbor. */
	public Steps and(Pos from, Pos to, double ticks) {
		return new Steps(danger, Stream.concat(moves.stream(), Stream.of(new Moves.Move(to, to.y() - from.y(), ticks, true))).toList());
	}

	/** How many ticks it takes to go along these places in that world, without end when one does not lead to the next. Cost: danger beside them does not count. */
	public static double along(Grid grid, List<Pos> places) {
		double ticks = 0;
		for (int i = 1; i < places.size(); i++) {
			Moves.Move move = grid.steps(places.get(i - 1)).to(places.get(i));
			if (move == null) return Double.POSITIVE_INFINITY;
			ticks += move.ticks();
		}
		return ticks;
	}

	public boolean leadTo(Pos place) {
		return to(place) != null;
	}

	private Moves.Move to(Pos place) {
		return moves.stream().filter(move -> move.to().equals(place)).findFirst().orElse(null);
	}

	/**
	 * How far down from a place: as far as {@link Danger} follows whoever slips there. Derived: that is farther than they go, at most to the place one block and a
	 * part of one below the deepest fall, and the block below it (2 more than {@link Grid#mostDrop}).
	 */
	private static int below(Grid grid) {
		return Fall.deepest(grid);
	}

	/** The places from which what is to be known of the steps can depend on that block, see {@link #reads}. */
	static List<Pos> readers(Grid grid, Pos block) {
		List<Pos> all = new ArrayList<>();
		for (int x = block.x() - ASIDE; x <= block.x() + ASIDE; x++) {
			for (int z = block.z() - ASIDE; z <= block.z() + ASIDE; z++) {
				for (int y = block.y() - ABOVE - grid.mostLift(); y <= block.y() + below(grid); y++) all.add(new Pos(x, y, z));
			}
		}
		return all;
	}

	/** Whether what is to be known of the steps from a place can depend on one of the blocks between these two corners. */
	static boolean reads(Grid grid, Pos from, Pos low, Pos high) {
		return from.x() >= low.x() - ASIDE && from.x() <= high.x() + ASIDE && from.z() >= low.z() - ASIDE && from.z() <= high.z() + ASIDE
			&& from.y() >= low.y() - ABOVE - grid.mostLift() && from.y() <= high.y() + below(grid);
	}

	/** Whether what is to be known of the steps from a place can depend on one of these blocks, none of which is lower than {@code lowest} or higher than {@code highest}. */
	static boolean reads(Grid grid, Pos from, int lowest, int highest, Predicate<Pos> blocks) {
		for (int y = Math.max(lowest, from.y() - below(grid)); y <= Math.min(highest, from.y() + ABOVE + grid.mostLift()); y++) {
			for (int x = from.x() - ASIDE; x <= from.x() + ASIDE; x++) {
				for (int z = from.z() - ASIDE; z <= from.z() + ASIDE; z++) if (blocks.test(new Pos(x, y, z))) return true;
			}
		}
		return false;
	}
}
