package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * The moves of a player who climbs, in what is {@link Cell.Kind#CLIMBABLE}: up and down in it, off it to a floor beside it, and onto it from there or from below.
 * A player who hangs in such a block, see {@link Grid#hangs}, can have the feet at any height in it. They let go only right above a floor that they fall onto
 * without harm, or above more to climb.
 *
 * <p>Design choice: nobody climbs from one column to the next without a floor in between. Cost: vines that go on beside those that end are not reached.
 */
final class Climb {
	/** Vanilla: the upward speed after a tick of jump, or of pushing against something, on what one climbs ({@code LivingEntity.handleRelativeFrictionAndCalculateMovement}). */
	private static final double PULL = 0.2;
	/** Vanilla: how fast somebody slides down there who presses nothing ({@code LivingEntity.handleOnClimbable}). They fall no farther than from where they let go. */
	static final double SLIDE = 0.15;
	/** Derived: ticks to get up one block, at (0.2 - 0.08) * 0.98 blocks per tick, because gravity and drag come after the pull (8.5). */
	static final double UP = Moves.rounded(1 / ((PULL - Body.GRAVITY) * Body.VERTICAL_DRAG));
	/** Derived: ticks to get down one block (6.7). */
	static final double DOWN = Moves.rounded(1 / SLIDE);

	private Climb() {
	}

	/** The moves of a player who hangs in {@code from}; none when there is nothing to climb in it. */
	static List<Moves.Move> from(Grid grid, Pos from) {
		Cell rung = grid.cell(from);
		if (!rung.isClimbable()) return List.of();
		// Vanilla: nobody can hold on in scaffolding, and as a rule there is a floor in each block of it.
		Stream<Moves.Move> aside = rung.top() > 0 ? Stream.empty() : from.beside().stream().map(side -> off(grid, from, side));
		return Stream.concat(Stream.of(up(grid, from), letDown(grid, from)), aside).filter(Objects::nonNull).toList();
	}

	/**
	 * Up into the block above, or null: from what is climbed, or with a jump from a floor below it, which is high enough for that and not for one more. On top of
	 * scaffolding the player stands.
	 */
	static Moves.Move up(Grid grid, Pos from) {
		Pos above = from.up(1);
		Cell next = grid.cell(above);
		boolean climbs = next.isClimbable() || next.hasRoom() && grid.cell(from).equals(Cell.SCAFFOLDING);
		return climbs && grid.cell(above.up(1)).hasRoom() ? new Moves.Move(above, 1, UP, true) : null;
	}

	/**
	 * Down through the scaffolding that the player stands on, or null when it is something else. It lets down who sneaks, and with a ladder or vines at the feet,
	 * sneaking holds them there (vanilla {@code LivingEntity.handleOnClimbable}).
	 */
	static Moves.Move down(Grid grid, Place from) {
		if (!from.ground().isClimbable()) return null;
		Cell feet = grid.cell(from.pos());
		return !feet.isClimbable() || feet.equals(Cell.SCAFFOLDING) ? letDown(grid, from.pos()) : null;
	}

	private static Moves.Move letDown(Grid grid, Pos from) {
		Pos below = from.down(1);
		return grid.cell(below).isClimbable() ? new Moves.Move(below, -1, DOWN, true) : letGo(grid, from);
	}

	/** Down to the first floor or the first thing to climb below the lowest rung, or null when that is so deep that it can hurt, or something else is in the way. */
	private static Moves.Move letGo(Grid grid, Pos lowest) {
		for (Pos to = lowest.down(1); ; to = to.down(1)) {
			Place place = grid.place(to);
			Cell cell = grid.cell(to);
			// What is climbed catches them at its top.
			double deep = lowest.y() - (place != null ? place.floor() : to.y() + 1);
			if (Fall.hurts(deep, grid.mostDrop()) || place != null && Fall.tramples(place.ground(), deep)) return null;
			if (place != null || cell.isClimbable()) return new Moves.Move(to, to.y() - lowest.y(), DOWN + Body.fallTicks(deep), true);
			if (!cell.isWide()) return null;
		}
	}

	/** See {@link Grid#slidesToFloor}. */
	static boolean slidesToFloor(Grid grid, Pos from) {
		for (Pos at = from; !grid.standable(at); ) {
			Moves.Move down = letDown(grid, at);
			if (down == null) return false;
			at = down.to();
		}
		return true;
	}

	/**
	 * Onto what is climbed in {@code rung}, beside that place or with its top right below the edge there; or null. Never onto the lowest rung: whoever gets onto it
	 * at its foot slides out of it before they can hold on, and falls. Cost: a ladder that begins at the height of a floor beside it, without one under it, is not
	 * climbed from there.
	 */
	static Moves.Move onto(Grid grid, Place from, Pos rung) {
		Cell cell = grid.cell(rung);
		if (cell.top() > 0 || !grid.cell(rung.down(1)).isClimbable() || !reaches(cell, rung, from) || !isFree(grid, rung, from)) return null;
		return new Moves.Move(rung, rung.y() - from.floor(), Moves.ticks(0) + DOWN * (from.floor() - rung.y()), true);
	}

	/** Off to a floor in the column of {@code side}, a neighbor, or null. */
	private static Moves.Move off(Grid grid, Pos rung, Pos side) {
		for (Pos at : List.of(side.up(1), side)) {
			Place to = grid.place(at);
			if (to != null && reaches(grid.cell(rung), rung, to) && isFree(grid, rung, to)) {
				return new Moves.Move(at, to.floor() - rung.y(), Moves.ticks(0) + UP * (to.floor() - rung.y()), true);
			}
		}
		return null;
	}

	/**
	 * Whether the feet of somebody who hangs in that rung get as high as a floor beside it. From the upper edge of a ladder they walk up a bit more, as from any
	 * other floor.
	 */
	private static boolean reaches(Cell cell, Pos rung, Place floor) {
		double higher = floor.floor() - rung.y();
		boolean hasEdge = cell.bars(floor.pos().x() - rung.x(), floor.pos().z() - rung.z());
		return higher >= 0 && higher <= 1 + (hasEdge ? Body.STEP_HEIGHT : 0);
	}

	/**
	 * Whether there is room for the body on both sides with the feet as high as that floor, and nothing in between. Design choice: nobody climbs right into a doorway,
	 * because they cannot stand still in front of the door to open it. Cost: hardly any, as there is a floor in front of most doors.
	 */
	private static boolean isFree(Grid grid, Pos rung, Place floor) {
		List<Pos> room = new ArrayList<>(floor.room(floor.floor()));
		for (int y = (int) Math.floor(floor.floor()); y < floor.floor() + Body.HEIGHT; y++) room.add(new Pos(rung.x(), y, rung.z()));
		for (Pos p : room) {
			Cell cell = grid.cell(p);
			Pos other = p.sameColumn(rung) ? floor.pos() : rung;
			if (!cell.hasRoom() || cell.kind() == Cell.Kind.DOORWAY || cell.bars(other.x() - p.x(), other.z() - p.z())) return false;
		}
		return true;
	}

	/** Whether the way between these places is one of these moves, and not one that the player walks. */
	static boolean leads(Grid grid, Pos from, Pos to) {
		List<Moves.Move> moves = Moves.from(grid, from).stream().filter(move -> move.to().equals(to)).toList();
		return !moves.isEmpty() && moves.stream().allMatch(Moves.Move::climbs);
	}
}
