package wayfarer.core.road;

import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.stream.Stream;

/**
 * A part of a road: from one place to a neighboring one.
 *
 * @param dig       the blocks that have to be dug first, in this order; none where walking is enough
 * @param floor     the blocks that have to be placed after that, in this order, so that the next place has a floor; none where it has one
 * @param sides     the blocks to place beside that floor once the player is there, see {@link Paving#sides}
 * @param walkTicks how long it takes to walk
 * @param digTicks  how long it takes to dig, and what a floor that is dug away or filled in counts for more, see {@link Digging}
 */
public record Step(Pos from, Pos to, List<Pos> dig, List<Pos> floor, List<Pos> sides, double walkTicks, double digTicks) {
	/** Whether the place that it leads to gets its floor from this step. */
	boolean paves() {
		return !floor.isEmpty();
	}

	/** All blocks that matter for it: what is dug and placed, and the floor of the place that it leads to, which is the block below or a partial one in the place itself. */
	List<Pos> blocks() {
		return Stream.of(dig, floor, sides, List.of(to, to.down(1))).flatMap(List::stream).toList();
	}

	/**
	 * What the step counts for without the blocks to place, some of which can be there by then; only the time to walk counts for more
	 * beside {@code danger}, as in {@link wayfarer.core.nav.Danger}.
	 */
	double cost(double danger) {
		return walkTicks * danger + digTicks;
	}
}
