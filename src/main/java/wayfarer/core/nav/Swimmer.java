package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.List;

/**
 * Follows a route that begins in water or lava: swims to the shore, see {@link Swim}, and walks on from there as a {@link Walker}. Jump takes the player
 * up to the surface, keeps them there and lifts them onto the shore. Sneak takes them down a waterfall.
 */
final class Swimmer implements Follower {
	private final Grid grid;
	private final boolean keepsToSteps;
	/** The places of the route, from the start on. */
	private final List<Pos> places;
	/** The index of the first one to stand on. */
	private final int shore;
	/** The index of the one that the player swims to. */
	private int next = 1;
	private int ticksOnStep;
	/** Goes on from the shore, or null before that. */
	private Walker walker;

	/** @param route leads out of the water */
	Swimmer(Grid grid, Pos start, List<Pos> route, boolean keepsToSteps) {
		this.grid = grid;
		this.keepsToSteps = keepsToSteps;
		places = new ArrayList<>(route);
		places.addFirst(start);
		int first = 1;
		while (grid.swims(places.get(first))) first++;
		shore = first;
	}

	@Override
	public Walker.Move tick(Motion m) {
		if (walker == null && standsAshore(m)) {
			walker = new Walker(grid, places.get(shore), Walker.stepsFrom(m.feet(), places.get(shore), places.subList(shore + 1, places.size())), keepsToSteps);
		}
		return walker == null ? swim(m) : walker.tick(m);
	}

	private boolean standsAshore(Motion m) {
		return m.onGround() && m.over(places.get(shore)) && Math.abs(m.y() - grid.floor(places.get(shore))) < Walker.EPSILON;
	}

	private Walker.Move swim(Motion m) {
		if (!grid.standable(places.get(shore))) return end(Walker.State.WAY_CHANGED);
		// Also beside the waterfall, because whoever has slipped out of it does not have to get back in.
		while (goesDown(next) && m.y() < places.get(next).y() + 1) reach(next);
		for (int i = beforeFall(); i >= next; i--) {
			if (m.over(places.get(i)) && m.y() >= places.get(i).y()) reach(i);
		}
		if (++ticksOnStep > Walker.STEP_TICKS) return end(Walker.State.STUCK);
		if (goesDown(next)) return dive(m, places.get(next));
		int ahead = ahead(m);
		Pos target = places.get(ahead);
		// Rises on the spot only where there is a wall beside them.
		boolean rises = ahead > next || target.sameColumn(places.get(next - 1));
		if (rises && !isOpen(m, ahead)) return new Walker.Move(Walker.State.WALKING, Float.NaN, Keys.NONE, true);
		// Held all along the surface, where they leap out of the water a little. Measured: 70 ticks against a stream and 67 through a tunnel, but 77
		// and 72 when it is held only in the lower half of the block. Not above the block: in a waterfall it would take them up.
		return new Walker.Move(Walker.State.WALKING, yaw(m, target), Keys.FORWARD, ahead == shore ? jumpsAshore(m) : m.y() < target.y() + 1);
	}

	private void reach(int index) {
		next = index + 1;
		ticksOnStep = 0;
	}

	/** Whether the way leads down a waterfall to the place with that index. The shore can be lower than the water, too, but nobody dives there. */
	private boolean goesDown(int index) {
		return index < shore && places.get(index).y() < places.get(index - 1).y();
	}

	/**
	 * The index of the last place in the water before the way goes down, or before the shore. The places after a waterfall do not count until the player
	 * is down there, because they can be right below the ones before it.
	 */
	private int beforeFall() {
		int last = next - 1;
		while (last + 1 < shore && !goesDown(last + 1)) last++;
		return last;
	}

	/** Down in the middle of the waterfall: beside it nothing slows the fall, and on the edge that the water comes over, sneak would hold them back. */
	private static Walker.Move dive(Motion m, Pos column) {
		boolean inside = m.isInside(column);
		return new Walker.Move(Walker.State.WALKING, inside ? Float.NaN : yaw(m, column), inside ? Keys.NONE : Keys.FORWARD, false, inside, false);
	}

	/** The index of the place to swim toward, which is the one after the last that they are above or below already. */
	private int ahead(Motion m) {
		for (int i = beforeFall(); i >= next; i--) {
			if (m.over(places.get(i))) return i + 1;
		}
		return next;
	}

	/** Whether they can swim to the side toward that place already, because there is nothing but water from the height of the feet up to it. */
	private boolean isOpen(Motion m, int ahead) {
		Pos place = places.get(ahead);
		for (int y = (int) Math.floor(m.y()); y <= place.y(); y++) {
			if (!grid.swims(new Pos(place.x(), y, place.z()))) return false;
		}
		return true;
	}

	/** Not higher than onto a shore that is lower than the water, because the ceiling may be low there. */
	private boolean jumpsAshore(Motion m) {
		double floor = grid.floor(places.get(shore));
		return floor < places.get(shore - 1).y() + 1 ? m.y() < floor - Walker.EPSILON : !isOnEdge(m);
	}

	/** Whether the player is held up by the edge of the shore already, where they would only hop with jump. */
	private boolean isOnEdge(Motion m) {
		return m.onGround() && m.y() > grid.floor(places.get(shore)) - Walker.EPSILON;
	}

	private static float yaw(Motion m, Pos target) {
		return Walker.yaw(m.toMiddleX(target, Gap.WHOLE), m.toMiddleZ(target, Gap.WHOLE));
	}

	private static Walker.Move end(Walker.State why) {
		return new Walker.Move(why, Float.NaN, Keys.NONE, false);
	}

	@Override
	public Way way() {
		int reached = walker == null ? next - 1 : places.size() - 1 - walker.way().all() + walker.way().done();
		List<Way.Spot> ahead = places.subList(reached, places.size()).stream().map(place -> Way.Spot.of(grid, place)).toList();
		return new Way(ahead, Way.Spot.of(grid, places.getLast()), reached, places.size() - 1);
	}

	@Override
	public int maxTicks() {
		// The walk from the shore can begin with a step into the middle of it.
		return shore * Walker.STEP_TICKS + Walker.maxTicks(places.size() - shore);
	}
}
