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
 * same level, {@link Body#CLIMB} up with a jump, or down a drop of up to {@link Body#MAX_DROP}. It never digs, places,
 * swims or jumps over gaps. Costs are in game ticks.
 */
public final class PathFinder {
	/**
	 * Design choice: four times the reach of {@code surroundings}, so a target the AI saw is in range. The route is
	 * searched once, over the chunks the client has loaded at that moment; at the vanilla default render distance
	 * ({@code Options.renderDistance}: 12 chunks, 192 blocks) that covers it, but the smallest (2 chunks, 32 blocks)
	 * does not. Cost: farther targets take several calls, and at a small render distance a far target gives NO_PATH.
	 */
	public static final int MAX_DISTANCE = 64;
	/**
	 * Derived from a measurement: one search that visited every one of 40,193 places in reach took 72 ms the first
	 * time and 31 to 38 ms after that (superflat world, render distance 5, an Apple Silicon Mac, a temporary game
	 * test calling find with an unreachable target), about 1.8 microseconds per place when cold. Design choice: one
	 * search may hold the client thread for about one tick ({@code SharedConstants.MILLIS_PER_TICK}, 50 ms), which is
	 * about 27,000 places; rounded down. Not measured: natural terrain, slower machines. Cost: a target behind a large
	 * maze gives NO_PATH.
	 */
	public static final int MAX_VISITED = 25_000;
	/**
	 * Measured: 10 flat steps took 48 ticks from the goto call to its answer (temporary game test, stone platform,
	 * survival).
	 */
	static final double WALK_TICKS = 4.8;
	/** Measured: 5 steps each one block up took 61 ticks, the same way as {@link #WALK_TICKS}. */
	static final double CLIMB_TICKS = 12.2;
	/**
	 * Measured: 4 steps each down a drop of 3 took 58 ticks, the same way as {@link #WALK_TICKS}. Not measured:
	 * shorter drops, which are faster, so they cost a little too much.
	 */
	static final double DROP_TICKS = 14.5;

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
				int rise = next.y() - n.pos().y();
				double cost = n.cost() + (rise == 0 ? WALK_TICKS : rise > 0 ? CLIMB_TICKS : DROP_TICKS);
				Double known = best.get(next);
				if (known != null && known <= cost) continue;
				best.put(next, cost);
				cameFrom.put(next, n.pos());
				open.add(new Node(next, cost, estimate(next, goal), order++));
			}
		}
		return Result.of(Failure.NO_ROUTE);
	}

	/** Every move covers one block horizontally and costs at least {@link #WALK_TICKS}, so this never overestimates. */
	private static double estimate(Pos p, Pos goal) {
		return (Math.abs(goal.x() - p.x()) + Math.abs(goal.z() - p.z())) * WALK_TICKS;
	}

	/** The standing places one move away from {@code from}, a standing place. */
	static List<Pos> moves(Grid grid, Pos from) {
		List<Pos> out = new ArrayList<>(SIDES.length);
		boolean jumpRoom = grid.open(from.up(Body.ROOM), Body.JUMP_ROOM - Body.ROOM);
		for (int[] side : SIDES) {
			Pos next = from.offset(side[0], 0, side[1]);
			if (grid.standable(next)) {
				out.add(next);
			} else if (jumpRoom && grid.standable(next.up(Body.CLIMB))) {
				out.add(next.up(Body.CLIMB));
			} else if (grid.open(next, Body.ROOM)) {
				Pos landing = landing(grid, next);
				if (landing != null) out.add(landing);
			}
		}
		return out;
	}

	/** Where a fall from the open space {@code edge} ends, or null if it is too deep or lands somewhere unsafe. */
	private static Pos landing(Grid grid, Pos edge) {
		for (int drop = 1; drop <= Body.MAX_DROP; drop++) {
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
