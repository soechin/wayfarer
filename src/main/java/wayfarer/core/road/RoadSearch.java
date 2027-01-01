package wayfarer.core.road;

import wayfarer.core.nav.Danger;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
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
 * and {@link Trip#EAGER} were measured with an experiment that could also place blocks, the others with this class.
 */
public final class RoadSearch {
	/**
	 * Design choice: the search is done when the road gets so many steps nearer to the target than the player has been. Measured
	 * together with {@link RoadPlan#STEPS}: without blocks to place, all 223 roads made in such parts could be walked back, and none led
	 * in circles; 8 did when only where the search began counted. Cost: a dead end that is longer than this is only noticed inside it.
	 */
	static final int AHEAD = 24;
	/**
	 * Design choice: the most places to look at. Measured, before a search went on after an end that {@link #isStranded}: 9 of 10 searches
	 * that found a road took less than 7,000, and the longest 24,929. Cost: a search that finds nothing often takes all of them.
	 */
	static final int MAX_VISITED = 25_000;
	/**
	 * Design choice: a turn counts for as much as about 4 blocks more to walk, so that the road is easy to walk. Measured: about
	 * half as many turns, and hardly any right after another. Cost: roads take up to 5% longer, in one part of the Nether 25%.
	 */
	private static final int TURN = 20;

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
	 * @param near      the same of those that will do as well, see {@link Trip}; null if there is a road or no such place was tried
	 * @param obstacles without a road, why there was no digging or placing in some places
	 */
	public record Result(List<Step> steps, Failure failure, Pos nearest, Pos near, Set<Obstacle> obstacles) {
		public boolean found() {
			return failure == null;
		}
	}

	/**
	 * A place, and the step that leads there from the place before; null at the start.
	 *
	 * @param before the way until then, or null at the start
	 * @param placed the blocks to place for it that are not placed for the places before
	 * @param guards those beside its floor, also when they are placed for a place before; none when there are too few for all of them
	 * @param blocks how many blocks the player still carries then
	 */
	private record Node(Pos pos, Trail<Node> before, Step step, List<Pos> placed, List<Pos> guards, int blocks, double cost, double estimate, long order) {
		/** The way that ends here. What matters for the place is its floor, its room, and what is dug and placed for it. */
		Trail<Node> way() {
			List<Pos> blocks = new ArrayList<>(List.of(pos.down(1), pos.up(Paving.ROOM - 1)));
			blocks.addAll(placed);
			if (step != null) blocks.addAll(step.dig());
			return new Trail<>(before, this, blocks);
		}
	}

	private final Ground ground;
	/** What counts for the {@link Danger}: a fire on the road is dug like any other block, so that it is no reason to lead around it. */
	private final Grid puttingOut;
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
	/** Of the ends found so far that are {@link #isStranded}, the one that is the least {@link #offTarget}, or null while there is none. */
	private Node stranded;
	private boolean blocksRunOut;
	private long order;
	private int visited;
	private Pos nearest;
	private Pos near;

	/**
	 * @param before the place that the player came from, or null; to go on in the same direction is no turn
	 * @param start  where the player is
	 * @param radius how wide the {@link Corridor} is, one of {@link Corridor#RADII}
	 */
	RoadSearch(Ground ground, Trip trip, Pos before, Pos start, int radius) {
		this.ground = ground;
		puttingOut = ground.puttingOut();
		this.trip = trip;
		this.before = before;
		this.start = start;
		slope = new Slope(trip.origin(), trip.target());
		enough = Math.max(0, trip.at(start).closest() - AHEAD);
		corridor = new Corridor(start, trip.target(), trip.left(start) - enough, radius);
		digging = new Digging(ground);
		nearest = start;
		List<Pos> sides = digging.sides(start);
		boolean enoughBlocks = sides.size() <= ground.blocks();
		add(start, null, null, enoughBlocks ? sides : sides.subList(0, ground.blocks()), enoughBlocks ? sides : List.of(), ground.blocks(), 0);
	}

	/** Looks at so many places more, and answers the result, or null if it is not done yet. */
	Result advance(int places) {
		if (!ground.standable(start)) return new Result(List.of(), Failure.START_NOT_STANDABLE, null, null, Set.of());
		for (int i = 0; i < places; i++) {
			Node node = next();
			if (node == null) return failed(Failure.NO_WAY);
			if (trip.left(node.pos()) <= enough) {
				int nearer = stranded == null ? 1 : offTarget(stranded) - offTarget(node);
				if (nearer >= 0 && !isStranded(node)) return found(node);
				if (nearer > 0) stranded = node;
			}
			if (++visited > MAX_VISITED) return failed(Failure.SEARCH_LIMIT);
			if (distance(node.pos()) < distance(nearest)) nearest = node.pos();
			if ((near == null || distance(node.pos()) < distance(near)) && trip.near().test(node.pos())) near = node.pos();
			if (node.before() == null || !isInRoomOfTarget(node.pos())) goOnFrom(node);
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
		boolean paved = node.step() != null && node.step().paves();
		if (paved && isHigherThanNeeded(node.pos())) return;
		double danger = Danger.factor(puttingOut, node.pos(), node.guards());
		Pos last = node.before() == null ? before : node.before().last().pos();
		Trail<Node> way = node.way();
		for (Step step : digging.steps(node.pos(), paved, corridor::contains)) {
			Pos to = step.to();
			if (step.paves() && isHigherThanNeeded(to)) continue;
			double turn = last == null || node.pos().straightOn(last, to) ? 0 : TURN;
			double cost = node.cost() + step.cost(danger) + turn + slope.ticks(to);
			Double known = best.get(to);
			// Before the blocks, as those take the longest to find out.
			if (known != null && known <= cost) continue;
			List<Node> near = way.near(step.blocks());
			List<Pos> blocks = missing(near, step);
			List<Pos> guards = step.sides();
			if (blocks.size() > node.blocks()) {
				if (step.paves()) {
					blocksRunOut = true;
					continue;
				}
				blocks = blocks.subList(0, node.blocks());
				guards = List.of();
			}
			cost += blocks.size() * Paving.TICKS;
			if (known != null && known <= cost || cutsItself(near, step)) continue;
			add(to, way, step, blocks, guards, node.blocks(), cost);
		}
	}

	private void add(Pos pos, Trail<Node> before, Step step, List<Pos> placed, List<Pos> guards, int carried, double cost) {
		best.put(pos, cost);
		open.add(new Node(pos, before, step, placed, guards, carried - placed.size(), cost, trip.ticksLeft(pos), order++));
	}

	/**
	 * Whether a road that ends there leads out on a bridge higher than the target, from which it may never get down again, because there is no
	 * step down through the air. Design choice: the search goes on then, and another end takes the place of this one only when it is less
	 * {@link #offTarget}, or just as much but on firm ground. On a ledge far above the target or in a tunnel far below a sea, a road would get
	 * stuck as well. Measured on 960 drawn seas of lava, 12 to 50 blocks wide, with targets up to 12 blocks below the top of the far shore: all
	 * roads arrive. When each block too high counts for 20 ticks more instead, only 159 of 240 arrive from a cliff 9 blocks high, because digging
	 * down takes longer than that. On drawn ground like the Nether it is 498 of 507 instead of 479. Cost: long
	 * roads between islands in the air take 7% longer.
	 */
	private boolean isStranded(Node end) {
		return end.pos().y() > trip.target().y() && end.step().paves();
	}

	/**
	 * Whether a bridge there is higher than one that leads on already, and that one is above the target itself. As no step leads down through the
	 * air, there is nothing better to find on it. Measured on a sea of lava 100 blocks wide with the target below its surface: a search looks at
	 * 2,100 places, the first one at 6,700, and without this at all {@link #MAX_VISITED}. Cost: a rock that only a higher bridge leads to, and that
	 * the road could get down through, is not found. This happened on none of 507 drawn roads on ground like the Nether.
	 */
	private boolean isHigherThanNeeded(Pos bridge) {
		return stranded != null && bridge.y() > stranded.pos().y();
	}

	/** How many blocks the end is above or below the target. */
	private int offTarget(Node end) {
		return Math.abs(end.pos().y() - trip.target().y());
	}

	/**
	 * The blocks that have to be placed for the step, without those that are placed on the way there. A side in the
	 * room of a place on the way is none either: the world is searched as it is now, but by then that place has a floor below it. A floor
	 * there is refused by {@link #cutsItself}.
	 *
	 * @param near the places on the way for which one of {@link Step#blocks} matters
	 */
	private static List<Pos> missing(List<Node> near, Step step) {
		List<Pos> missing = new ArrayList<>(step.floor());
		missing.addAll(step.sides());
		for (Node n : near) {
			missing.removeAll(n.placed());
			Pos place = n.pos();
			missing.removeIf(block -> isInRoom(block, place));
		}
		return missing;
	}

	/**
	 * Whether the step would dig away the floor of the target or of a place on the way, needs one dug away on it, or
	 * puts a block for its own floor into the room of one.
	 *
	 * @param near as for {@link #missing}
	 */
	private boolean cutsItself(List<Node> near, Step step) {
		if (step.dig().contains(floor(trip.target()))) return true;
		Pos floor = floor(step.to());
		for (Node n : near) {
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

	private double distance(Pos pos) {
		return Goal.at(trip.target()).distance(pos);
	}

	/** Without a way to the target, or as far as that is known. */
	private Result failed(Failure why) {
		if (stranded != null) return found(stranded);
		Set<Obstacle> obstacles = digging.obstacles();
		if (blocksRunOut) obstacles.add(Obstacle.NO_BLOCKS);
		return new Result(List.of(), why, nearest, near, obstacles);
	}

	private static Result found(Node end) {
		List<Step> steps = new ArrayList<>();
		for (Node n = end; n.before() != null; n = n.before().last()) steps.add(n.step());
		Collections.reverse(steps);
		return new Result(steps, null, null, null, Set.of());
	}
}
