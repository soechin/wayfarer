package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Finds a walking route between two places to stand with A*, using the {@link Moves} between neighbors. It never digs,
 * places, swims or jumps over gaps. Costs are in game ticks, and beside {@link Danger} each counts for more.
 */
public final class PathFinder {
	/**
	 * Design choice: a round number, not derived from anything. It keeps one call short, so that the AI can look around
	 * and change its mind in between: 64 blocks straight ahead on flat ground take about 300 ticks (64 * 4.63). Cost:
	 * farther targets take several calls. A nearer target may still not be loaded: the smallest render distance is
	 * 2 chunks, 32 blocks.
	 */
	public static final int MAX_DISTANCE = 64;
	/**
	 * Design choice: few enough that one search holds the client thread for about one tick at most, and many enough for
	 * real terrain. Measured with a temporary game test in the Nether, caves and mountains (8 biomes, 24 starting places,
	 * targets on every floor within {@link #MAX_DISTANCE}): of 960 targets that can be walked to, 958 were found, half of
	 * them within about 1,000 places. Cost: a target behind a large maze gives NO_PATH.
	 */
	public static final int MAX_VISITED = 25_000;

	/** Why there is no route. */
	public enum Failure {
		/** The player is not in a place to stand. */
		START_NOT_STANDABLE,
		/** The target is in an area that is not loaded, so whether one can stand there is unknown. */
		GOAL_NOT_LOADED,
		/** The target is loaded, but not a place to stand. */
		GOAL_NOT_STANDABLE,
		/** Every place that can be reached was tried, up to the edge of the loaded area. */
		NO_ROUTE,
		/** Every place that can be reached was tried, and none is at the edge of the loaded area: there is no way out. */
		NO_WAY_OUT,
		/** {@link #MAX_VISITED} places were tried. */
		TOO_FAR_TO_SEARCH
	}

	/**
	 * Either the places to step on, in order, ending at the goal and without the start; or why there are none.
	 *
	 * @param nearest without a route, the place nearest to the goal in a straight line among those that were tried; null
	 *                if there is a route or nothing was tried
	 */
	public record Result(List<Pos> steps, Failure failure, Pos nearest) {
		static Result of(Failure failure, Pos nearest) {
			return new Result(List.of(), failure, nearest);
		}

		public boolean found() {
			return failure == null;
		}
	}

	private record Node(Pos pos, double cost, double estimate, long order) {
	}

	private PathFinder() {
	}

	/** Whether the horizontal distance from {@code from} to {@code goal} is over {@link #MAX_DISTANCE}. */
	public static boolean tooFar(Pos from, Goal goal) {
		return Math.hypot(goal.x() - from.x(), goal.z() - from.z()) > MAX_DISTANCE;
	}

	public static Result find(Grid grid, Pos start, Goal goal) {
		if (!grid.standable(start)) return Result.of(Failure.START_NOT_STANDABLE, null);
		int y = goal.y() == null ? start.y() : goal.y(); // an area is loaded at every height or at none
		if (grid.cell(goal.x(), y, goal.z()).kind() == Cell.Kind.UNLOADED) return Result.of(Failure.GOAL_NOT_LOADED, null);
		if (goal.y() != null && !grid.standable(new Pos(goal.x(), y, goal.z()))) return Result.of(Failure.GOAL_NOT_STANDABLE, null);
		// Ties go to the node nearer the goal, then to the older one, so a search always gives the same route.
		PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble((Node n) -> n.cost() + n.estimate())
			.thenComparingDouble(Node::estimate).thenComparingLong(Node::order));
		Map<Pos, Double> best = new HashMap<>();
		Map<Pos, Pos> cameFrom = new HashMap<>();
		long order = 0;
		open.add(new Node(start, 0, estimate(start, goal), order++));
		best.put(start, 0.0);
		int visited = 0;
		Pos nearest = start;
		while (!open.isEmpty()) {
			Node n = open.poll();
			if (n.cost() > best.get(n.pos())) continue;
			if (goal.reachedAt(n.pos())) return new Result(route(cameFrom, start, n.pos()), null, null);
			if (++visited > MAX_VISITED) return Result.of(Failure.TOO_FAR_TO_SEARCH, nearest);
			if (goal.distance(n.pos()) < goal.distance(nearest)) nearest = n.pos();
			// Once for each place and not for each move, because it reads about as many blocks as all four moves together.
			double danger = Danger.factor(grid, n.pos());
			for (Moves.Move move : Moves.from(grid, n.pos())) {
				Pos next = move.to();
				double cost = n.cost() + Moves.ticks(move.step()) * danger;
				Double known = best.get(next);
				if (known != null && known <= cost) continue;
				best.put(next, cost);
				cameFrom.put(next, n.pos());
				open.add(new Node(next, cost, estimate(next, goal), order++));
			}
		}
		boolean mayGoOn = best.keySet().stream().anyMatch(p -> Moves.atEdgeOfLoaded(grid, p));
		return Result.of(mayGoOn ? Failure.NO_ROUTE : Failure.NO_WAY_OUT, nearest);
	}

	/** Every move covers one block horizontally and costs at least one block of walking, so this never overestimates. */
	private static double estimate(Pos p, Goal goal) {
		return (Math.abs(goal.x() - p.x()) + Math.abs(goal.z() - p.z())) * Moves.ticks(0);
	}

	private static List<Pos> route(Map<Pos, Pos> cameFrom, Pos start, Pos end) {
		List<Pos> steps = new ArrayList<>();
		for (Pos p = end; !p.equals(start); p = cameFrom.get(p)) steps.add(p);
		Collections.reverse(steps);
		return steps;
	}
}
