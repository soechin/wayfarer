package wayfarer.core.road;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Danger;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Which block to place where a floor is missing. The one place that decides it, for roads and for what is mined out of the way back. */
public final class Flooring {
	private Flooring() {
	}

	/**
	 * The id of the block to place at {@code floor}, or nothing without a fitting one. On the ground it is one like the block below it, or else like one beside
	 * it, so that the ground looks as before, or else any natural one. Where the floor hangs, it is the one that stays there the longest.
	 *
	 * @param ids     the id of the block at a position, without {@code minecraft:}
	 * @param carries whether the player carries a block with that id
	 */
	public static Optional<String> block(Grid grid, Pos floor, Function<Pos, String> ids, Predicate<String> carries) {
		if (hangs(grid, floor)) return FloorBlocks.ALL.stream().filter(carries).findFirst();
		Stream<String> alike = Stream.concat(Stream.of(floor.down(1)), floor.beside().stream()).map(ids).map(FloorBlocks::like).filter(FloorBlocks.ALL::contains);
		return Stream.concat(alike, FloorBlocks.ON_GROUND.stream()).filter(carries).findFirst();
	}

	/** Whether whoever falls through there gets hurt, falls deep, or gets into water. */
	private static boolean hangs(Grid grid, Pos floor) {
		if (Danger.beside(grid, floor.x(), floor.y() + 1, floor.z()) > 1) return true;
		// Not deep, so something is there.
		Pos below = floor;
		while (grid.cell(below).kind() == Cell.Kind.OPEN) below = below.down(1);
		return grid.cell(below).isWater();
	}
}
