package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.List;

/**
 * The moves between neighboring places to stand, and how long they take in game ticks: one block north, east, south or
 * west, walking over differences up to {@link Body#STEP_HEIGHT}, jumping up to {@link Body#JUMP_HEIGHT}, or falling
 * {@link Grid#mostDrop} blocks and a part of one.
 */
public final class Moves {
	/**
	 * A move to a neighboring place.
	 *
	 * @param step how much higher the feet get in one go; negative on the way down. On stairs, seen from their low side,
	 *             the lower half takes its part of the difference.
	 * @param ticks how long it takes
	 * @param climbs whether it is one of those of {@link Climb}
	 * @param intoDoorway whether that place is in one, see {@link Grid#isDoorway}
	 */
	record Move(Pos to, double step, double ticks, boolean climbs, boolean intoDoorway) {
		Move(Pos to, double step, double ticks, boolean climbs) {
			this(to, step, ticks, climbs, false);
		}

		Move(Pos to, double step, double ticks) {
			this(to, step, ticks, false);
		}
	}

	/**
	 * Design choice: times are whole 1024ths of a tick. A double adds those up without rounding, so two ways that take equally long
	 * count as equal, whatever the order of their moves. Cost: a move is off by up to 0.0005 ticks.
	 */
	private static final double PARTS = 1024;
	/**
	 * Vanilla: {@code FoodConstants.HEALTH_TICK_COUNT}, the ticks in which a player who has eaten enough gets back 1 health, which is what a step that burns
	 * them costs ({@code MagmaBlock.stepOn}). So a way around that takes less time than to heal is taken.
	 */
	private static final double HEALING = 80;

	private Moves() {
	}

	/** The moves away from {@code from}, which has room for the body. Without a floor there are only those of a player who hangs there. */
	static List<Move> from(Grid grid, Pos from) {
		Place start = grid.place(from);
		if (start == null) return Climb.from(grid, from);
		List<Move> out = new ArrayList<>();
		Gap gap = Gap.WHOLE;
		boolean climbs = false;
		for (Pos p : start.room(start.floor())) {
			Cell cell = grid.cell(p);
			gap = gap.and(Gap.of(cell));
			climbs |= cell.isClimbable();
		}
		for (Pos side : from.beside()) {
			if (gap.isOpenTo(side.x() - from.x(), side.z() - from.z())) add(out, toward(grid, start, side));
			add(out, over(grid, start, side));
		}
		// What they climb begins at the head at the latest.
		if (climbs) add(out, Climb.up(grid, from));
		add(out, Climb.down(grid, start));
		return out;
	}

	private static void add(List<Move> moves, Move move) {
		if (move != null) moves.add(move);
	}

	/** The move up a wall on that side that is too high for a jump, or null, see {@link Grid#lift}. */
	private static Move over(Grid grid, Place from, Pos side) {
		for (int up = Body.CLIMB; up <= grid.mostLift() + Body.CLIMB; up++) {
			Place to = grid.place(side.up(up));
			int blocks = to == null ? 0 : lift(from, to);
			if (blocks == 0 || blocks > grid.mostLift() || to.ground().givesWay() || !isFree(grid, from, to)) continue;
			double ticks = grid.lift(from.pos(), blocks) + ticks(from, to, to.floor() - from.floor() - blocks);
			if (ticks < Double.POSITIVE_INFINITY) return new Move(to.pos(), to.floor() - from.floor(), ticks);
		}
		return null;
	}

	/** Whether there is room above both places up to the higher floor, and no leaf of a door or ladder that could be in the way. */
	private static boolean isFree(Grid grid, Place from, Place to) {
		return room(from, to).stream().map(grid::cell).allMatch(Cell::isWide);
	}

	/** How many blocks the player needs under their feet to jump up from there to a neighboring place, which is none when a jump alone gets them there. */
	public static int lift(Place from, Place to) {
		return canClimb(from, to) ? 0 : (int) Math.ceil(to.floor() - from.floor() - Body.JUMP_HEIGHT);
	}

	/** The {@link Move#step} between two neighboring places, or NaN if that move is not possible without climbing. */
	static double step(Grid grid, Pos from, Pos to) {
		for (Move move : from(grid, from)) {
			if (!move.climbs() && move.to().equals(to)) return move.step();
		}
		return Double.NaN;
	}

	/** Whether a block beside {@code pos} is not loaded, so there may be a move that is not known yet. */
	static boolean atEdgeOfLoaded(Grid grid, Pos pos) {
		for (Pos side : pos.beside()) {
			if (grid.cell(side).kind() == Cell.Kind.UNLOADED) return true;
		}
		return false;
	}

	/** The one move to a side, or null: a body that gets to one floor, or to something to hang on, cannot pass through it to another. */
	private static Move toward(Grid grid, Place from, Pos side) {
		int y = from.pos().y();
		Pos pos = side.up(highest(from) - y);
		Cell in = grid.cell(pos);
		for (; pos.y() >= y - grid.mostDrop() - 1; pos = pos.down(1)) {
			Cell below = grid.cell(pos.down(1));
			Place to = Place.of(pos, in, below);
			if (to != null) {
				double step = step(from, to, grid.mostDrop());
				if (!Double.isNaN(step) && spares(grid, from, step) && isFree(grid, from, to, step)) return new Move(pos, step, ticks(from, to, step), false, isDoorway(grid, to, in));
			}
			// Where there is a floor to walk to nobody hangs on. The one below what they hang on is reached from there.
			Move onto = in.isClimbable() && pos.y() <= y ? Climb.onto(grid, from, pos) : null;
			if (onto != null) return onto;
			// The body passes through the block above the feet, so nothing below can be reached if there is no room.
			if (pos.y() <= y + 1 && !in.hasRoom()) return null;
			in = below;
		}
		return null;
	}

	/**
	 * The same as {@link Grid#isDoorway}, with fewer looks at the blocks: the feet are below the door only on a floor that is lower than a block.
	 *
	 * @param in what is in that place
	 */
	private static boolean isDoorway(Grid grid, Place place, Cell in) {
		Cell body = place.floor() > place.pos().y() ? grid.cell(place.pos().up(1)) : in;
		return body.kind() == Cell.Kind.DOORWAY;
	}

	/**
	 * Whether there is room for the body all the way, without the leaf of a door in between. Design choice: it never drops into a doorway or beside a ladder,
	 * because it could land on the edge of the leaf. Cost: hardly any, as there is a wall above most doors, and down along a ladder one climbs.
	 */
	private static boolean isFree(Grid grid, Place from, Place to, double step) {
		boolean drops = step < -Body.STEP_HEIGHT;
		for (Pos p : room(from, to)) {
			Cell cell = grid.cell(p);
			Pos other = p.sameColumn(to.pos()) ? from.pos() : to.pos();
			if (!cell.hasRoom() || cell.bars(other.x() - p.x(), other.z() - p.z())) return false;
			if (drops && !cell.isWide()) return false;
		}
		return true;
	}

	/** How high the feet can get with one move: a jump reaches the next block above them, and not the one after that. */
	public static int highest(Place from) {
		return (int) Math.ceil(from.floor()) + Body.CLIMB;
	}

	/**
	 * The blocks that need room for the body for a move to a neighboring place, from the top down, and those above {@code from} first. A
	 * move that does not go up needs no more room there than the body has already.
	 */
	public static List<Pos> room(Place from, Place to) {
		if (to.floor() <= from.floor()) return to.room(from.floor());
		// Between the two blocks the body is in both, at the height of the higher floor.
		List<Pos> room = from.room(to.floor());
		room.addAll(to.room(to.floor()));
		return room;
	}

	/** Whether a jump gets the player up to a neighboring place, whatever room there is; also when that is no higher. */
	public static boolean canClimb(Place from, Place to) {
		return rise(from, to) <= Body.JUMP_HEIGHT;
	}

	/** The {@link Move#step} to a neighboring place, or NaN if it is too high, so deep that it can hurt, or tramples a crop, whatever room there is. */
	public static double step(Place from, Place to) {
		return step(from, to, Body.MAX_DROP);
	}

	/** @param mostDrop see {@link Grid#mostDrop} */
	static double step(Place from, Place to, int mostDrop) {
		double step = rise(from, to);
		boolean possible = canClimb(from, to) && !(step > 0 && to.ground().givesWay()) && !Fall.hurts(from.floor() - to.floor(), mostDrop)
			&& !Fall.tramples(to.ground(), -step);
		return possible ? step : Double.NaN;
	}

	private static double rise(Place from, Place to) {
		double rise = to.floor() - from.floor();
		Place high = rise > 0 ? to : from;
		Place low = rise > 0 ? from : to;
		Cell ground = high.ground();
		boolean overLowerHalf = ground.kind() == Cell.Kind.STAIRS && ground.sideX() == low.pos().x() - high.pos().x()
			&& ground.sideZ() == low.pos().z() - high.pos().z();
		return overLowerHalf ? rise - Math.copySign(Cell.STAIR, rise) : rise;
	}

	/** Whether the player just walks a move with this step: no jump, and no fall off a ledge. */
	static boolean walked(double step) {
		return Math.abs(step) <= Body.STEP_HEIGHT;
	}

	/**
	 * Derived: the ticks of a move with this step, one block walked plus the time in the air: 4.6 when walked, 13.6 up,
	 * and 9.6, 11.6 and 13.6 down 1, 2 and 3. Checked in the game, 8 steps minus 3 so that starting and stopping cancel
	 * out: 4.6, 12.0, 10.0, 13.0 and 14.0. Design choice: the same on every floor. Cost: on soul sand a block takes 8.0 ticks (derived: vanilla
	 * keeps only 0.4 of the speed there each tick, {@code Block.getSpeedFactor}, which makes 0.098 / (1 - 0.4 * 0.546) blocks per tick), so a
	 * way around it that would be quicker is not taken.
	 */
	public static double ticks(double step) {
		double walk = rounded(Body.walkTicks());
		if (walked(step)) return walk;
		return walk + (step > 0 ? Body.climbTicks() : Body.fallTicks(-step));
	}

	/**
	 * The same between two places, with the time to heal when it burns. Derived: one half of the way is over each of them, and where the floor burns the player
	 * sneaks, see {@link HotFloor}.
	 */
	public static double ticks(Place from, Place to, double step) {
		return ticks(step) + sneaking(from) + sneaking(to) + (burns(from, step) ? HEALING : 0);
	}

	/** Whether the player can afford that step: it does not burn them, or they have health to spare. */
	public static boolean spares(Grid grid, Place from, double step) {
		return !burns(from, step) || grid.sparesHealth();
	}

	/** Whether that step burns the player once, although they sneak: they have to let go of sneak at the edge, see {@link Walker#EDGE}. */
	private static boolean burns(Place from, double step) {
		return from.ground().isHot() && step < -Body.STEP_HEIGHT;
	}

	/** How much longer it takes to cross half of that place than at a walk: 5.4 ticks where the player sneaks. */
	private static double sneaking(Place place) {
		return place.ground().isHot() ? rounded(Body.walkTicks() * (1 / Body.SNEAKING_SPEED - 1) / 2) : 0;
	}

	/** See {@link #PARTS}. */
	static double rounded(double ticks) {
		return Math.rint(ticks * PARTS) / PARTS;
	}
}
