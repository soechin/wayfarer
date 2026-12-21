package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Finds a walking route between two standing places with A*. Moves are one block north, east, south or west: on the
 * same level, one block up with a jump, or down a drop of up to {@link #MAX_DROP}. It never digs, places, swims or
 * jumps over gaps.
 */
public final class PathFinder {
	/**
	 * Design choice: far enough to cross what the AI sees around it, near enough that the area is loaded at the
	 * smallest render distance (2 chunks, vanilla) around a player who walks there step by step. Cost: farther
	 * targets have to be reached in legs.
	 */
	public static final int MAX_DISTANCE = 64;
	/** Vanilla: the safe_fall_distance attribute is 3, so a fall of 3 blocks does no damage. */
	public static final int MAX_DROP = 3;
	/**
	 * Design choice: a straight walk of {@link #MAX_DISTANCE} looks at a few hundred places; this leaves room for long
	 * detours while keeping one search to a short pause of the client thread (not measured). Cost: a target behind a
	 * large maze is reported as not found.
	 */
	public static final int MAX_VISITED = 50_000;
	/** Design choice: a flat step is the unit. */
	static final double WALK_COST = 1;
	/** Design choice: a jump or a fall takes longer than a flat step, so flat routes win when they are not longer. */
	static final double CLIMB_COST = 2;

	private static final int[][] SIDES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

	/** Why there is no route. */
	public enum Failure {
		/** The player is not standing on a full block with room above. */
		START_NOT_STANDABLE,
		/** The target is not a place to stand. */
		GOAL_NOT_STANDABLE,
		/** Every reachable place was tried. */
		NO_ROUTE,
		/** {@link #MAX_VISITED} places were tried. */
		TOO_FAR_TO_SEARCH
	}

	/** Either the places to step on, in order, ending at the goal and without the start; or why there are none. */
	public record Result(List<Pos> steps, Failure failure) {
		static Result of(Failure failure) {
			return new Result(List.of(), failure);
		}

		public boolean found() {
			return failure == null;
		}
	}

	private record Node(Pos pos, double cost, double estimate, long order) {
	}

	private PathFinder() {
	}

	/** Whether the horizontal distance from {@code from} to {@code to} is over {@link #MAX_DISTANCE}. */
	public static boolean tooFar(Pos from, Pos to) {
		return Math.hypot(to.x() - from.x(), to.z() - from.z()) > MAX_DISTANCE;
	}

	public static Result find(Grid grid, Pos start, Pos goal) {
		if (!grid.standable(start)) return Result.of(Failure.START_NOT_STANDABLE);
		if (!grid.standable(goal)) return Result.of(Failure.GOAL_NOT_STANDABLE);
		// Ties go to the node nearer the goal, then to the older one, so a search always gives the same route.
		PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble((Node n) -> n.cost() + n.estimate())
			.thenComparingDouble(Node::estimate).thenComparingLong(Node::order));
		Map<Pos, Double> best = new HashMap<>();
		Map<Pos, Pos> cameFrom = new HashMap<>();
		long order = 0;
		open.add(new Node(start, 0, estimate(start, goal), order++));
		best.put(start, 0.0);
		int visited = 0;
		while (!open.isEmpty()) {
			Node n = open.poll();
			if (n.cost() > best.get(n.pos())) continue;
			if (n.pos().equals(goal)) return new Result(route(cameFrom, start, goal), null);
			if (++visited > MAX_VISITED) return Result.of(Failure.TOO_FAR_TO_SEARCH);
			for (Pos next : moves(grid, n.pos())) {
				double cost = n.cost() + (next.y() == n.pos().y() ? WALK_COST : CLIMB_COST);
				Double known = best.get(next);
				if (known != null && known <= cost) continue;
				best.put(next, cost);
				cameFrom.put(next, n.pos());
				open.add(new Node(next, cost, estimate(next, goal), order++));
			}
		}
		return Result.of(Failure.NO_ROUTE);
	}

	/** Every move covers one block horizontally and costs at least {@link #WALK_COST}, so this never overestimates. */
	private static double estimate(Pos p, Pos goal) {
		return (Math.abs(goal.x() - p.x()) + Math.abs(goal.z() - p.z())) * WALK_COST;
	}

	/** The standing places one move away from {@code from}, a standing place. */
	static List<Pos> moves(Grid grid, Pos from) {
		List<Pos> out = new ArrayList<>(SIDES.length);
		boolean headroom = grid.cell(from.up(2)) == Cell.OPEN;
		for (int[] side : SIDES) {
			Pos next = from.offset(side[0], 0, side[1]);
			if (grid.standable(next)) {
				out.add(next);
			} else if (headroom && grid.standable(next.up(1))) {
				out.add(next.up(1));
			} else if (grid.cell(next) == Cell.OPEN && grid.cell(next.up(1)) == Cell.OPEN) {
				Pos landing = landing(grid, next);
				if (landing != null) out.add(landing);
			}
		}
		return out;
	}

	/** Where a fall from the open space {@code edge} ends, or null if it is too deep or lands somewhere unsafe. */
	private static Pos landing(Grid grid, Pos edge) {
		for (int drop = 1; drop <= MAX_DROP; drop++) {
			Pos p = edge.down(drop);
			if (grid.cell(p) != Cell.OPEN) return null;
			if (grid.cell(p.down(1)) == Cell.SOLID) return p;
		}
		return null;
	}

	private static List<Pos> route(Map<Pos, Pos> cameFrom, Pos start, Pos goal) {
		List<Pos> steps = new ArrayList<>();
		for (Pos p = goal; !p.equals(start); p = cameFrom.get(p)) steps.add(p);
		Collections.reverse(steps);
		return steps;
	}
}
