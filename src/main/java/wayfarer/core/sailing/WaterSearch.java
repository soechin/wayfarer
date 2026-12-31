package wayfarer.core.sailing;

import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Finds the way for a boat with A*, from corner to corner of the blocks of water. It goes where the player gets to the target the soonest, with the rest of the
 * way on foot in a straight line, as nobody knows what is there. Costs are in game ticks. A way that ends on the water because no more is loaded counts like one
 * that ends on a shore, and so does one to where the search has stopped at its limit. Cost: where the land behind a shore is a swamp or a mountain, another shore can
 * be the better one.
 */
public final class WaterSearch {
	/**
	 * Measured: a boat at 0.36 blocks a tick stood still for 2 ticks at a row of lily pads, until they were gone. Derived: what it had come to in speed is worth 9
	 * ticks, see {@link Boat}. So a way around them that is up to 4 blocks longer is taken.
	 */
	private static final double PADS = 11;
	/**
	 * What a boat costs besides the way, in game ticks. Measured on 120 crossings of a river that is 12 blocks wide: 7 until the player sits in it, 28 to 42 for turning and
	 * for getting up speed, and 37 to 41 to get out, to break it and to pick it up, or about 95 where they had to swim after it, which was every third time.
	 */
	private static final double HANDLING = 80;
	/**
	 * Design choice: what a boat is worth that has to stay on the water, in game ticks, see {@link Shore#picksUp()}. So a lower shore is the better one when it is up to 16
	 * blocks away along the bank, there by boat and back on foot. Derived: a new one takes 5 planks, which are 2 logs, and each of them takes 60 ticks by hand (vanilla:
	 * {@code Blocks.logProperties} and {@code BlockBehaviour.getDestroyProgress}). Cost: whoever needs no boat any more goes a longer way than they would have to.
	 */
	private static final double BOAT = 120;
	/**
	 * Derived: how far the target is at most from the corner at which a way ends when no walk is left, in blocks. It is a shore beside one of the four blocks around
	 * that corner then, up to 2 blocks from it to one side and 1 to the other, or one of these four. To walk from a shore that is not the target takes longer for
	 * each block than a boat does. So what is left of a way always takes at least as long as a boat for the distance to the target without this much.
	 */
	private static final double BESIDE = Math.hypot(2, 1);
	private static final int[][] SIDES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
	private static final int[][] SLANTS = {{1, -1}, {1, 1}, {-1, 1}, {-1, -1}};

	/**
	 * What the way has to bring the player so that it is worth it.
	 *
	 * @param ashore how near to the target a shore has to be
	 * @param onward the same for a place on the water from which nobody knows yet how it goes on, so that several calls do not lead back and forth
	 * @param walks  how long it takes to walk to each place that they can get to on foot, in game ticks: to one of those they go by boat only when that is quicker, or
	 *               else they would get into the boat and out of it again on the same shore
	 */
	public record Gain(double ashore, double onward, Map<Pos, Double> walks) {
		/** For one on land who is this far away from the target. */
		public static Gain onFoot(double now, Map<Pos, Double> walks) {
			return new Gain(now, now, walks);
		}

		/** For one who sits in a boat this far away from it, and has to get out somewhere. */
		public static Gain afloat(double now) {
			return new Gain(Double.POSITIVE_INFINITY, now, Map.of());
		}
	}

	/**
	 * What came of a search.
	 *
	 * @param voyage  the best way, or null when there is none
	 * @param noShore whether there is none because nobody gets out on what is beside the water nearer to the target, such as a bank that is too high
	 */
	public record Found(Voyage voyage, boolean noShore) {
	}

	private record Node(Pos pos, double cost, double estimate, long order) implements Comparable<Node> {
		double all() {
			return cost + estimate;
		}

		/** Ties go to the one nearer to the target, then to the older one, so that a search always gives the same way. */
		@Override
		public int compareTo(Node other) {
			int first = Double.compare(all(), other.all());
			if (first == 0) first = Double.compare(estimate, other.estimate);
			return first == 0 ? Long.compare(order, other.order) : first;
		}
	}

	/** Where a way can end, and how long all of it takes from the start to the target. */
	private record Ending(Pos corner, Voyage.End end, Pos shore, double ticks) {
	}

	private final Waters waters;
	private final Grid land;
	private final Goal target;
	private final Gain gain;
	private final PriorityQueue<Node> open = new PriorityQueue<>();
	private final Map<Pos, Double> best = new HashMap<>();
	private final Map<Pos, Pos> cameFrom = new HashMap<>();
	private final Map<Pos, Voyage.Start> starts = new HashMap<>();
	private final Map<Pos, Boolean> known = new HashMap<>();
	private long order;
	/** The best one so far, or null. */
	private Ending ending;
	/** Whether something is beside the water near enough to the target onto which nobody gets out. */
	private boolean meetsBanks;
	/** The same for a shore, whether it is worth it to go there by boat or not. */
	private boolean meetsShores;

	private WaterSearch(Waters waters, Grid land, Goal target, Gain gain) {
		this.waters = waters.remembered();
		this.land = land;
		this.target = target;
		this.gain = gain;
	}

	/**
	 * Looks for the best way.
	 *
	 * @param starts where it can begin; those on no water count for nothing
	 * @param target where the player wants to get to, at any height
	 */
	public static Found find(Waters waters, Grid land, Collection<Voyage.Start> starts, Goal target, Gain gain) {
		return new WaterSearch(waters, land, target, gain).find(starts);
	}

	private Found find(Collection<Voyage.Start> from) {
		for (Voyage.Start start : from) {
			if (carries(start.corner()) && reach(start.corner(), start.ticks())) starts.put(start.corner(), start);
		}
		int visited = 0;
		while (!open.isEmpty() && visited < PathFinder.MAX_VISITED) {
			Node node = open.poll();
			if (ending != null && ending.ticks() <= node.all()) break;
			if (isOutdated(node)) continue;
			visited++;
			visit(node);
		}
		// What it has not looked at is as unknown as what is not loaded. On open sea it gets no farther than this.
		if (visited == PathFinder.MAX_VISITED) open.stream().filter(node -> !isOutdated(node)).forEach(this::onward);
		return ending == null ? new Found(null, meetsBanks && !meetsShores) : new Found(voyage(), false);
	}

	/** Whether a quicker way to that corner has been found since. */
	private boolean isOutdated(Node node) {
		return node.cost() > best.get(node.pos());
	}

	/** Takes note of a way to that corner; answers whether it is the best one there so far. */
	private boolean reach(Pos corner, double cost) {
		if (best.getOrDefault(corner, Double.POSITIVE_INFINITY) <= cost) return false;
		best.put(corner, cost);
		open.add(new Node(corner, cost, Math.max(0, target.distance(corner) - BESIDE) * Boat.TICKS, order++));
		return true;
	}

	private void visit(Node node) {
		Pos at = node.pos();
		if (Waters.around(at).anyMatch(target::reachedAt)) end(new Ending(at, Voyage.End.THERE, null, node.cost()));
		Waters.around(at).flatMap(block -> block.beside().stream()).filter(block -> !waters.at(block).carries()).distinct().forEach(block -> {
			if (waters.at(block) == Water.UNKNOWN) onward(node);
			else ashore(node, block);
		});
		for (int[] side : SIDES) go(node, at.offset(side[0], 0, side[1]), 1);
		for (int[] slant : SLANTS) {
			boolean around = carries(at.offset(slant[0], 0, 0)) && carries(at.offset(0, 0, slant[1]));
			if (around) go(node, at.offset(slant[0], 0, slant[1]), Math.sqrt(2));
		}
	}

	private void go(Node from, Pos to, double blocks) {
		if (!carries(to)) return;
		double cost = from.cost() + blocks * Boat.TICKS + (waters.hasPads(to) ? PADS : 0);
		if (reach(to, cost)) cameFrom.put(to, from.pos());
	}

	private boolean carries(Pos corner) {
		return known.computeIfAbsent(corner, waters::carries);
	}

	private void onward(Node node) {
		if (target.distance(node.pos()) < gain.onward()) end(new Ending(node.pos(), Voyage.End.ONWARD, null, node.cost() + walk(node.pos())));
	}

	private void ashore(Node node, Pos block) {
		Shore shore = Shore.beside(land, node.pos(), block);
		Pos to = shore == null ? block : shore.pos();
		if (target.distance(to) >= gain.ashore()) return;
		meetsBanks |= shore == null;
		meetsShores |= shore != null;
		if (shore == null) return;
		double cost = node.cost() + (shore.picksUp() ? 0 : BOAT);
		if (cost + HANDLING < gain.walks().getOrDefault(to, Double.POSITIVE_INFINITY)) end(new Ending(node.pos(), Voyage.End.SHORE, to, cost + walk(to)));
	}

	private double walk(Pos from) {
		return target.distance(from) * Moves.ticks(0);
	}

	private void end(Ending other) {
		if (ending == null || other.ticks() < ending.ticks()) ending = other;
	}

	private Voyage voyage() {
		List<Pos> corners = new ArrayList<>();
		for (Pos at = ending.corner(); at != null; at = cameFrom.get(at)) corners.add(at);
		Collections.reverse(corners);
		return new Voyage(starts.get(corners.getFirst()), List.copyOf(corners), ending.end(), ending.shore());
	}
}
