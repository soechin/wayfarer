package wayfarer.core.road;

import wayfarer.core.nav.Danger;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Finds the next part of a road with A*, using the steps of {@link Digging} inside a {@link Corridor}. It works in portions, as
 * it can take longer than a game tick. Costs are in game ticks, and beside {@link Danger} walking counts for more, as for a walk. It
 * looks at the world as it is, and keeps count of the blocks that the road needs so far.
 *
 * <p>Where a number below was measured, that was outside the game, on saved terrain of the Overworld and the Nether. {@link #TURN}
 * and {@link #EAGER} were measured with an experiment that could also place blocks, the others with this class.
 */
public final class RoadSearch {
	/**
	 * Design choice: the search is done when the road gets so many steps nearer to the target than the player has been. Measured
	 * together with {@link RoadPlan#STEPS}: without blocks to place, all roads made in such parts could be walked back, and 1 of 223 led
	 * in circles; 8 did when only where the search began counted. Cost: a dead end that is longer than this is only noticed inside it.
	 */
	static final int AHEAD = 24;
	/**
	 * Design choice: the most places to look at. Measured: 9 of 10 searches that found a road took less than 7,000, and
	 * the longest 24,929. Cost: a search that finds nothing often takes all of them.
	 */
	static final int MAX_VISITED = 25_000;
	/**
	 * Design choice: a turn counts for as much as about 4 blocks more to walk, so that the road is easy to walk. Measured: about
	 * half as many turns, and hardly any right after another. Cost: roads take up to 5% longer, in one part of the Nether 25%.
	 */
	private static final int TURN = 20;
	/**
	 * Design choice: what is left to do counts double, which is more than it can be sure of. Measured: a third fewer places to look
	 * at. Cost: the road is not always the cheapest one; of each kind of road, the middle one took up to 6% longer.
	 */
	private static final int EAGER = 2;
	/**
	 * Design choice: a road that is only found as far as a hanging place counts for so much more for each block that this is higher
	 * than the target, because there is no step down through the air. Measured, with plenty of blocks: without this, 6 of the
	 * 183 roads that arrive without any blocks led out into the air and got no further; with it, 1 did not arrive. Cost: where only a
	 * bridge leads on, the search tries more places before it.
	 */
	private static final int STRANDED = 20;
	private static final double WALK = Moves.ticks(0);
	/** What a step up or down takes longer than one on the same height. */
	private static final double UP = Moves.ticks(1) - WALK;
	private static final double DOWN = Moves.ticks(-1) - WALK;

	/** Why there is no road. */
	public enum Failure {
		/** The player is not in a place to stand. */
		START_NOT_STANDABLE,
		/** Every place in the corridor that can be reached was tried. */
		NO_WAY,
		/** {@link #MAX_VISITED} places were tried. */
		SEARCH_LIMIT
	}

	/**
	 * Either the next steps of the road, or why there are none.
	 *
	 * @param nearest   without a road, the place nearest to the target in a straight line among those that were tried; null if there
	 *                  is a road or nothing was tried
	 * @param obstacles without a road, why there was no digging or placing in some places
	 */
	public record Result(List<Step> steps, Failure failure, Pos nearest, Set<Obstacle> obstacles) {
		public boolean found() {
			return failure == null;
		}
	}

	/**
	 * A place, and the step that leads there from the place before; both null at the start.
	 *
	 * @param placed the blocks to place for it that are not placed for the places before
	 * @param blocks how many blocks the player still carries then
	 */
	private record Node(Pos pos, Node parent, Step step, List<Pos> placed, int blocks, double cost, double estimate, long order) {
	}

	private final Ground ground;
	private final Trip trip;
	private final Slope slope;
	private final Pos before;
	private final Pos start;
	private final Corridor corridor;
	private final int enough;
	private final Digging digging;
	/** Ties go to the node nearer the target, then to the older one, so a search always gives the same road. */
	private final PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble((Node n) -> n.cost() + n.estimate())
		.thenComparingDouble(Node::estimate).thenComparingLong(Node::order));
	private final Map<Pos, Double> best = new HashMap<>();
	private boolean blocksRunOut;
	private long order;
	private int visited;
	private Pos nearest;

	/**
	 * @param before the place that the player came from, or null; to go on in the same direction is no turn
	 * @param start  where the player is
	 * @param radius how wide the {@link Corridor} is, one of {@link Corridor#RADII}
	 */
	RoadSearch(Ground ground, Trip trip, Pos before, Pos start, int radius) {
		this.ground = ground;
		this.trip = trip;
		this.before = before;
		this.start = start;
		slope = new Slope(trip.origin(), trip.target());
		enough = Math.max(0, trip.at(start).closest() - AHEAD);
		corridor = new Corridor(start, trip.target(), trip.left(start) - enough, radius);
		digging = new Digging(ground);
		nearest = start;
		List<Pos> sides = digging.sides(start);
		add(start, null, null, sides.subList(0, Math.min(sides.size(), ground.blocks())), ground.blocks(), 0);
	}

	/** Looks at so many places more, and answers the result, or null if it is not done yet. */
	Result advance(int places) {
		if (!ground.standable(start)) return new Result(List.of(), Failure.START_NOT_STANDABLE, null, Set.of());
		for (int i = 0; i < places; i++) {
			Node node = next();
			if (node == null) return failed(Failure.NO_WAY);
			if (trip.left(node.pos()) <= enough) return new Result(road(node), null, null, Set.of());
			if (++visited > MAX_VISITED) return failed(Failure.SEARCH_LIMIT);
			if (distance(node.pos()) < distance(nearest)) nearest = node.pos();
			if (node.parent() == null || !isInRoomOfTarget(node.pos())) goOnFrom(node);
		}
		return null;
	}

	/** The most promising node left, without those for which a cheaper way was found later, or null. */
	private Node next() {
		Node node = open.poll();
		while (node != null && node.cost() > best.get(node.pos())) node = open.poll();
		return node;
	}

	private void goOnFrom(Node node) {
		double danger = Danger.factor(ground, node.pos());
		Pos last = node.parent() == null ? before : node.parent().pos();
		boolean paved = node.step() != null && node.step().paves();
		for (Step step : digging.steps(node.pos(), paved, corridor::contains)) {
			Pos to = step.to();
			double turn = last == null || node.pos().straightOn(last, to) ? 0 : TURN;
			double cost = node.cost() + step.cost(danger) + turn + slope.ticks(to);
			Double known = best.get(to);
			// Before the blocks, as those take the longest to find out.
			if (known != null && known <= cost) continue;
			List<Pos> blocks = missing(node, step);
			if (blocks.size() > node.blocks()) {
				if (step.paves()) {
					blocksRunOut = true;
					continue;
				}
				blocks = blocks.subList(0, node.blocks());
			}
			cost += blocks.size() * Paving.TICKS;
			if (known != null && known <= cost || cutsItself(node, step)) continue;
			add(to, node, step, blocks, node.blocks(), cost);
		}
	}

	private void add(Pos pos, Node parent, Step step, List<Pos> placed, int carried, double cost) {
		best.put(pos, cost);
		boolean stranded = step != null && step.paves() && trip.left(pos) <= enough;
		double estimate = estimate(pos) + (stranded ? Math.max(0, pos.y() - trip.target().y()) * STRANDED : 0);
		open.add(new Node(pos, parent, step, placed, carried - placed.size(), cost, estimate, order++));
	}

	/**
	 * The blocks that have to be placed for the step after {@code node}, without those that are placed on the way there. A side in the
	 * room of a place on the way is none either: the world is searched as it is now, but by then that place has a floor below it. A floor
	 * there is refused by {@link #cutsItself}.
	 */
	private static List<Pos> missing(Node node, Step step) {
		List<Pos> missing = new ArrayList<>(step.floor());
		missing.addAll(step.sides());
		for (Node n = node; n != null && !missing.isEmpty(); n = n.parent()) {
			missing.removeAll(n.placed());
			Pos place = n.pos();
			missing.removeIf(block -> isInRoom(block, place));
		}
		return missing;
	}

	/**
	 * Whether the step would dig away the floor of the target or of a place on the way to {@code node}, needs one dug away on it, or
	 * puts a block for its own floor into the room of one.
	 */
	private boolean cutsItself(Node node, Step step) {
		if (step.dig().contains(floor(trip.target()))) return true;
		Pos floor = floor(step.to());
		for (Node n = node; n != null; n = n.parent()) {
			Pos place = n.pos();
			if (step.dig().contains(floor(place)) || n.step() != null && n.step().dig().contains(floor)) return true;
			if (step.floor().stream().anyMatch(block -> isInRoom(block, place))) return true;
		}
		return false;
	}

	private static boolean isInRoom(Pos block, Pos place) {
		return block.sameColumn(place) && block.y() >= place.y() && block.y() < place.y() + Paving.ROOM;
	}

	/**
	 * Whether the floor of {@code place} has to be dug away for the body at the target. A way through there leads nowhere, and as the
	 * cheapest one to the places around the target, it would keep out those that lead to it.
	 */
	private boolean isInRoomOfTarget(Pos place) {
		Pos target = trip.target();
		return List.of(target, target.up(1)).contains(floor(place));
	}

	/** The block that holds up whoever stands in {@code place}: a partial one is in that place itself. */
	private Pos floor(Pos place) {
		double top = ground.cell(place).top();
		return top > 0 && top < 1 ? place : place.down(1);
	}

	private double estimate(Pos pos) {
		int up = trip.target().y() - pos.y();
		return EAGER * (trip.left(pos) * WALK + Math.max(up, 0) * UP + Math.max(-up, 0) * DOWN);
	}

	private double distance(Pos pos) {
		return Goal.at(trip.target()).distance(pos);
	}

	private Result failed(Failure why) {
		Set<Obstacle> obstacles = digging.obstacles();
		if (blocksRunOut) obstacles.add(Obstacle.NO_BLOCKS);
		return new Result(List.of(), why, nearest, obstacles);
	}

	private static List<Step> road(Node end) {
		List<Step> steps = new ArrayList<>();
		for (Node n = end; n.parent() != null; n = n.parent()) steps.add(n.step());
		Collections.reverse(steps);
		return steps;
	}
}
