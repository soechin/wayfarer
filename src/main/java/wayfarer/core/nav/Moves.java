package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.List;

/**
 * The moves between neighboring places to stand, and how long they take in game ticks: one block north, east, south or
 * west, walking over differences up to {@link Body#STEP_HEIGHT}, jumping up to {@link Body#JUMP_HEIGHT}, or falling
 * {@link Body#MAX_DROP} blocks and a part of one.
 */
final class Moves {
	private static final int[][] SIDES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

	/**
	 * A move to a neighboring place.
	 *
	 * @param step how much higher the feet get in one go; negative on the way down. On stairs, seen from their low side,
	 *             the lower half takes its part of the difference.
	 */
	record Move(Pos to, double step) {
	}

	private Moves() {
	}

	/** The moves away from {@code from}, which has room for the body; none if there is no floor. */
	static List<Move> from(Grid grid, Pos from) {
		List<Move> out = new ArrayList<>(SIDES.length);
		Place start = grid.place(from);
		if (start == null) return out;
		for (int[] side : SIDES) {
			Move move = toward(grid, start, side[0], side[1]);
			if (move != null) out.add(move);
		}
		return out;
	}

	/** The {@link Move#step} between two neighboring places, or NaN if that move is not possible. */
	static double step(Grid grid, Pos from, Pos to) {
		for (Move move : from(grid, from)) {
			if (move.to().equals(to)) return move.step();
		}
		return Double.NaN;
	}

	/** Whether a block beside {@code pos} is not loaded, so there may be a move that is not known yet. */
	static boolean atEdgeOfLoaded(Grid grid, Pos pos) {
		for (int[] side : SIDES) {
			if (grid.cell(pos.offset(side[0], 0, side[1])).kind() == Cell.Kind.UNLOADED) return true;
		}
		return false;
	}

	/** The one move to a side, or null: a body that gets to one floor cannot pass through it to another. */
	private static Move toward(Grid grid, Place from, int dx, int dz) {
		int y = from.pos().y();
		// A jump reaches the next block above the feet, and not the one after that.
		int highest = (int) Math.ceil(from.floor()) + Body.CLIMB;
		Pos pos = from.pos().offset(dx, highest - y, dz);
		Cell in = grid.cell(pos);
		for (; pos.y() >= y - Body.MAX_DROP - 1; pos = pos.down(1)) {
			Cell below = grid.cell(pos.down(1));
			Place to = Place.of(pos, in, below);
			if (to != null) {
				double step = step(from, to);
				if (possible(grid, from, to, step)) return new Move(pos, step);
			}
			// The body passes through the block above the feet, so nothing below can be reached if that is not open.
			if (pos.y() <= y + 1 && in.kind() != Cell.Kind.OPEN) return null;
			in = below;
		}
		return null;
	}

	private static boolean possible(Grid grid, Place from, Place to, double step) {
		if (step > Body.JUMP_HEIGHT || from.floor() - to.floor() >= Body.MAX_DROP + 1) return false;
		if (step < -Body.STEP_HEIGHT && to.ground().kind() == Cell.Kind.FARMLAND) return false;
		// Between the two blocks the body is in both, at the height of the higher floor.
		double higher = Math.max(from.floor(), to.floor());
		return grid.fits(to, higher) && (higher == from.floor() || grid.fits(from, higher));
	}

	private static double step(Place from, Place to) {
		double rise = to.floor() - from.floor();
		Place high = rise > 0 ? to : from;
		Place low = rise > 0 ? from : to;
		Cell ground = high.ground();
		boolean overLowerHalf = ground.kind() == Cell.Kind.STAIRS && ground.lowX() == low.pos().x() - high.pos().x()
			&& ground.lowZ() == low.pos().z() - high.pos().z();
		return overLowerHalf ? rise - Math.copySign(Cell.STAIR, rise) : rise;
	}

	/** Whether the player just walks a move with this step: no jump, and no fall off a ledge. */
	static boolean walked(double step) {
		return Math.abs(step) <= Body.STEP_HEIGHT;
	}

	/**
	 * Derived: the ticks of a move with this step, one block walked plus the time in the air: 4.6 when walked, 13.6 up,
	 * and 9.6, 11.6 and 13.6 down 1, 2 and 3. Checked in the game, 8 steps minus 3 so that starting and stopping cancel
	 * out: 4.6, 12.0, 10.0, 13.0 and 14.0.
	 */
	static double ticks(double step) {
		if (walked(step)) return Body.walkTicks();
		return Body.walkTicks() + (step > 0 ? Body.climbTicks() : Body.fallTicks(-step));
	}
}
