package wayfarer.core.nav;

import java.util.List;

/** Follows a route one game tick at a time: says which way to face and which keys to press. */
public interface Follower {
	/** What to do in this tick, for a player who moves like that. */
	Walker.Move tick(Motion m);

	/** How far it has come. */
	Way way();

	/** The most ticks it can last. */
	int maxTicks();

	/**
	 * The one for a route from the {@link PathFinder}.
	 *
	 * @param grid         the world, read again on the way
	 * @param feet         the block that the feet are in
	 * @param start        where the route starts: a place to stand, or one in water
	 * @param route        the route, without the start; none when the player only has to get inside the start, which nobody has to in water
	 * @param keepsToSteps see {@link Walker}
	 */
	static Follower of(Grid grid, Pos feet, Pos start, List<Pos> route, boolean keepsToSteps) {
		if (grid.swims(start)) return new Swimmer(grid, start, route, keepsToSteps);
		return new Walker(grid, start, Walker.stepsFrom(feet, start, route), keepsToSteps);
	}
}
