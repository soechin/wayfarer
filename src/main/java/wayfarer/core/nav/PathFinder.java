package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;

/**
 * Finds a walking route between two places to stand with A*, using the {@link Moves} between neighbors. It never digs,
 * places or jumps over gaps, climbs where the grid tells of something to {@link Climb}, and swims only out of water in which the player is already, see
 * {@link Swim}. Costs are in game ticks, with
 * what the {@link Grid#delay} adds, and beside {@link Danger} each move counts for more. Of the routes that take equally long, it goes for
 * the one nearest to the straight line from the start to the target. For each place it keeps only the best way there, but for a doorway the best one from each
 * side, because the player can go on from there to other places when they come in from another side. So a route can lead through the same doorway twice.
 */
public final class PathFinder {
	/**
	 * Design choice: a round number, not derived from anything. It keeps one call short, so that the AI can look around
	 * and change its mind in between: 64 blocks straight ahead on flat ground take about 300 ticks (64 * 4.63). Cost:
	 * farther targets take several calls of goto, and no other tool walks to them but pen_animal, which goes on by itself. A nearer target may still not be loaded:
	 * the smallest render distance is 2 chunks, 32 blocks.
	 */
	public static final int MAX_DISTANCE = 64;
	/** How the reason ends when a goal is {@link #tooFar}. Whoever passes it on can tell by it that the player only has to come closer. */
	public static final String TOO_FAR = " blocks away, and this tool walks at most " + MAX_DISTANCE;
	/**
	 * Design choice: few enough that one search holds the client thread for about one tick at most, and many enough for
	 * real terrain. Measured with a temporary game test in the Nether, caves and mountains (8 biomes, 24 starting places,
	 * targets on every floor within {@link #MAX_DISTANCE}): of 960 targets that can be walked to, 958 were found, half of
	 * them within about 1,000 places. Cost: a target behind a large maze gives NO_PATH.
	 */
	public static final int MAX_VISITED = 25_000;

	/**
	 * Design choice: how many places to try for one {@link #away} from danger, which are those within about 5 steps on open ground. Cost: on a
	 * long bank beside lava the player stays where they are, one step from it.
	 */
	private static final int MAX_AWAY = 60;

	/**
	 * Design choice: how many places to try for one in water, which are those within about 20 steps on open ground. Derived: walking there takes
	 * 5 seconds (20 * 4.63 ticks), of the 15 for which a player burns who has been in lava (vanilla: {@code Entity.lavaIgnite}). Cost: water that
	 * is farther away is not used, although it would still save a little.
	 */
	private static final int MAX_TO_WATER = 1000;

	/** Why there is no route. */
	public enum Failure {
		/** The player is not in a place to stand, or hangs in one from which they get to none. */
		START_NOT_STANDABLE,
		/** The player swims, and no place to stand was found that they get to from there. */
		NO_SHORE,
		/** The target is in an area that is not loaded, so whether one can stand there is unknown. */
		GOAL_NOT_LOADED,
		/** The target is loaded, but not a place to stand, or none where a route can end. */
		GOAL_NOT_STANDABLE,
		/** Every place that can be reached was tried, up to the edge of the loaded area. */
		NO_ROUTE,
		/** Every place that can be reached was tried, and none is at the edge of the loaded area: there is no way out. */
		NO_WAY_OUT,
		/** As many places as allowed were tried. */
		TOO_FAR_TO_SEARCH
	}

	/**
	 * Either the places to step on, in order, ending at the goal and without the start; or why there are none.
	 *
	 * @param nearest without a route, the place nearest to the goal in a straight line among those that were tried and where one can end;
	 *                null if there is a route or no such place was tried
	 * @param ticks   how long the route takes, or 0 without one
	 */
	public record Result(List<Pos> steps, Failure failure, Pos nearest, double ticks) {
		static Result of(Failure failure, Pos nearest) {
			return new Result(List.of(), failure, nearest, 0);
		}

		public boolean found() {
			return failure == null;
		}

		/** This way and another one that begins where it ends, or why there is none. */
		public Result then(Result next) {
			if (!found()) return this;
			return next.found() ? new Result(Stream.concat(steps.stream(), next.steps.stream()).toList(), null, null, ticks + next.ticks) : next;
		}
	}

	/** What a search looks for. */
	public interface Target {
		boolean reachedAt(Pos p);

		/** The same with how long the way there takes. The search asks once for each place where a route can end, in the order of what is the most promising. */
		default boolean reachedAt(Pos p, double ticks) {
			return reachedAt(p);
		}

		/** How far that place is from the target, in blocks, to tell which one is the nearest when there is no way. */
		double distance(Pos p);

		/**
		 * What to add to the ticks of a way that has come that far, so that the most promising one is tried first. The way that is found is the
		 * shortest when this is never more than what is left of it.
		 */
		double estimate(Pos p);

		/** How many times as long the moves away from that place count, which is 1 as a rule. */
		default double factor(Pos p) {
			return 1;
		}

		/**
		 * How far that place is beside the straight line from {@code start} to the target, in any unit, to choose between ways that take
		 * equally long; always 0 when the target is no certain place.
		 */
		default double aside(Pos start, Pos p) {
			return 0;
		}
	}

	/**
	 * Whatever place fits and is the nearest to walk to.
	 *
	 * @param left for how many ticks it counts to go on from a place, which are added to the way there
	 */
	private record Nearest(Predicate<Pos> fits, ToDoubleFunction<Pos> left) implements Target {
		Nearest(Predicate<Pos> fits) {
			this(fits, _ -> 0);
		}

		@Override
		public boolean reachedAt(Pos p) {
			return distance(p) <= 0;
		}

		/** Only whether it fits, because nobody knows where the next one is. */
		@Override
		public double distance(Pos p) {
			return fits.test(p) ? 0 : 1;
		}

		@Override
		public double estimate(Pos p) {
			return left.applyAsDouble(p);
		}
	}

	/** @param before the one from which the player gets there, or null at the start */
	private record Node(Entry entry, Node before, double cost, double estimate, double aside, long order) implements Comparable<Node> {
		Pos pos() {
			return entry.place();
		}

		/**
		 * Ties go to the node nearer the goal, then to the one nearer the straight line, then to the older one, so a search always gives the same route. In this
		 * order it goes ahead along the line, instead of trying all that is beside it first. It is asked so often that comparators would take much of the time.
		 */
		@Override
		public int compareTo(Node other) {
			int first = Double.compare(cost + estimate, other.cost + other.estimate);
			if (first == 0) first = Double.compare(estimate, other.estimate);
			if (first == 0) first = Double.compare(aside, other.aside);
			return first == 0 ? Long.compare(order, other.order) : first;
		}
	}

	private PathFinder() {
	}

	/** Whether the horizontal distance from {@code from} to {@code goal} is over {@link #MAX_DISTANCE}. */
	public static boolean tooFar(Pos from, Goal goal) {
		return Math.hypot(goal.x() - from.x(), goal.z() - from.z()) > MAX_DISTANCE;
	}

	public static Result find(Grid grid, Pos start, Goal goal) {
		if (!grid.swims(start) && !isStart(grid, start)) return Result.of(Failure.START_NOT_STANDABLE, null);
		int y = goal.y() == null ? start.y() : goal.y(); // an area is loaded at every height or at none
		if (grid.cell(goal.x(), y, goal.z()).kind() == Cell.Kind.UNLOADED) return Result.of(Failure.GOAL_NOT_LOADED, null);
		Pos end = new Pos(goal.x(), y, goal.z());
		if (goal.y() != null && !(grid.standable(end) && grid.canEndAt(end))) return Result.of(Failure.GOAL_NOT_STANDABLE, null);
		return from(grid, start, goal, MAX_VISITED);
	}

	/** The way to the place to stand that a player who swims at {@code start} gets to soonest. */
	public static Result ashore(Grid grid, Pos start) {
		return ashore(grid, start, MAX_VISITED);
	}

	/** @param most how many places to try, at most {@link #MAX_VISITED} */
	public static Result ashore(Grid grid, Pos start, int most) {
		return from(grid, start, new Nearest(_ -> true), most);
	}

	/**
	 * Like {@link #ashore(Grid, Pos)}, but to the place from which they go on best. When there is none within the search limit, as on a wide sea,
	 * it is the nearest one: that search does not go ahead over the water, and gets farther to the other sides.
	 *
	 * @param left for how many ticks it counts to go on from a place
	 */
	public static Result ashore(Grid grid, Pos start, ToDoubleFunction<Pos> left) {
		Result best = from(grid, start, new Nearest(_ -> true, left), MAX_VISITED);
		return best.found() ? best : ashore(grid, start);
	}

	/** The way from {@code start}, where the player stands or hangs, to the nearest place like that. */
	public static Result nearest(Grid grid, Pos start, Predicate<Pos> fits) {
		return search(grid, start, new Nearest(fits), MAX_VISITED);
	}

	/** The way from {@code start}, where the player stands, to the nearest place with nothing beside it that hurts. */
	public static Result away(Grid grid, Pos start) {
		return search(grid, start, new Nearest(p -> !Danger.isBesideHarm(grid, p)), MAX_AWAY);
	}

	/**
	 * The way from {@code start}, where the player stands, to the nearest place in water. Whoever walks it needs the world {@link Grid#intoWater},
	 * too.
	 */
	public static Result toWater(Grid grid, Pos start) {
		return search(grid.intoWater(), start, new Nearest(grid::swims), MAX_TO_WATER);
	}

	/**
	 * Like {@link #find}, for a target that is not one certain place, and only for a player who does not swim.
	 *
	 * @param most how many places to try, at most {@link #MAX_VISITED} unless the grid itself has an end, such as one around a building
	 */
	public static Result search(Grid grid, Pos start, Target goal, int most) {
		return isStart(grid, start) ? from(grid, start, goal, most) : Result.of(Failure.START_NOT_STANDABLE, null);
	}

	private static boolean isStart(Grid grid, Pos place) {
		return grid.standable(place) || grid.hangs(place);
	}

	/** The same for one who may also swim. */
	public static Result searchAfloat(Grid grid, Pos start, Target goal, int most) {
		return grid.swims(start) ? from(grid, start, goal, most) : search(grid, start, goal, most);
	}

	private static Result from(Grid grid, Pos start, Target goal, int most) {
		return new Search(grid, start, goal, most).goOn(() -> true);
	}

	/** The same search as {@link #search}, made in parts, so that a long one does not hold up the game. The world may change between two of them. */
	public static final class Search {
		private final Grid grid;
		private final Pos start;
		private final Target goal;
		private final int most;
		private final PriorityQueue<Node> open = new PriorityQueue<>();
		private final Map<Entry, Double> best = new HashMap<>();
		/** Those that were tried, and the start: each counts as one place, from however many sides the player comes in. */
		private final Set<Pos> doorways = new HashSet<>();
		private long order;
		private int visited;
		private Pos nearest;

		/** @param start where the player stands, hangs or swims; the other arguments are those of {@link #search} */
		public Search(Grid grid, Pos start, Target goal, int most) {
			this.grid = grid;
			this.start = start;
			this.goal = goal;
			this.most = most;
			doorways.add(start);
			add(new Entry(start, null), null, 0);
			nearest = grid.restsAt(start) ? start : null;
		}

		/**
		 * Goes on with it; answers what came of it, or null when it is not over yet.
		 *
		 * @param hasTime asked after each place whether to try another one
		 */
		public Result goOn(BooleanSupplier hasTime) {
			while (!open.isEmpty()) {
				Node n = open.poll();
				if (n.cost() > best.get(n.entry())) continue;
				if (n.entry().from() == null || doorways.add(n.pos())) {
					Result end = visit(n);
					if (end != null) return end;
				}
				goOnFrom(n);
				if (!hasTime.getAsBoolean()) return null;
			}
			if (nearest == null) return nowhere();
			boolean mayGoOn = best.keySet().stream().anyMatch(entry -> Moves.atEdgeOfLoaded(grid, entry.place()));
			return Result.of(mayGoOn ? Failure.NO_ROUTE : Failure.NO_WAY_OUT, nearest);
		}

		/** The answer when no place to stand was found at all. */
		private Result nowhere() {
			return Result.of(grid.swims(start) ? Failure.NO_SHORE : Failure.START_NOT_STANDABLE, null);
		}

		/** Tries one place; answers the result if the search ends there, otherwise null. */
		private Result visit(Node n) {
			boolean canEnd = grid.restsAt(n.pos()) && grid.canEndAt(n.pos());
			if (canEnd && goal.reachedAt(n.pos(), n.cost())) return new Result(route(n), null, null, n.cost());
			if (++visited > most) return nearest == null ? nowhere() : Result.of(Failure.TOO_FAR_TO_SEARCH, nearest);
			if (canEnd && (nearest == null || goal.distance(n.pos()) < goal.distance(nearest))) nearest = n.pos();
			return null;
		}

		private void goOnFrom(Node n) {
			Pos before = n.before() == null ? null : n.before().pos();
			Steps steps = grid.steps(n.pos());
			double factor = steps.danger() * goal.factor(n.pos());
			for (Moves.Move move : steps.moves()) {
				Pos next = move.to();
				double cost = n.cost() + move.ticks() * factor + grid.delay(before, n.pos(), next);
				Entry entry = Entry.after(n.pos(), move);
				if (best.getOrDefault(entry, Double.POSITIVE_INFINITY) > cost) add(entry, n, cost);
			}
		}

		private void add(Entry entry, Node before, double cost) {
			best.put(entry, cost);
			open.add(new Node(entry, before, cost, goal.estimate(entry.place()), goal.aside(start, entry.place()), order++));
		}
	}

	private static List<Pos> route(Node end) {
		List<Pos> steps = new ArrayList<>();
		for (Node n = end; n.before() != null; n = n.before()) steps.add(n.pos());
		Collections.reverse(steps);
		return steps;
	}
}
