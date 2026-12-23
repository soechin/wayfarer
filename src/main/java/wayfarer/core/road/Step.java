package wayfarer.core.road;

import wayfarer.core.nav.Pos;

import java.util.List;

/**
 * A part of a road: from one place to a neighboring one.
 *
 * @param dig       the blocks that have to be dug first, in this order; none where walking is enough
 * @param walkTicks how long it takes to walk
 * @param digTicks  how long it takes to dig
 */
public record Step(Pos from, Pos to, List<Pos> dig, double walkTicks, double digTicks) {
	/** What the step counts for; only the time to walk counts for more beside {@code danger}, as in {@link wayfarer.core.nav.Danger}. */
	double cost(double danger) {
		return walkTicks * danger + digTicks;
	}
}
