package wayfarer.client.building;

import wayfarer.core.building.WaysOut;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The way back to the top of a pillar over which the player has got up, and which blocks would cut it. They need not get up again from there, so it can
 * lead over an edge from which they fall.
 */
final class WayBack {
	/**
	 * Places between which the player gets in both ways, with one way back for all of them.
	 *
	 * @param room what that way leads through, or null when there is none
	 */
	private record Start(Region around, Set<Pos> room) {
	}

	/**
	 * What a block does.
	 *
	 * @param world with that block
	 * @param cut   around places from which they do not get back then
	 * @param open  around places from which they do
	 */
	private record After(Grid world, List<Region> cut, List<Region> open) {
	}

	private final Grid world;
	private final Pos to;
	private final Plot plot;
	private final Predicate<Pos> reached;
	private final List<Start> starts = new ArrayList<>();
	/** For each block that was looked at. */
	private final Map<Pos, After> after = new HashMap<>();
	/** Whether each of them parts places between which the player gets in both ways. */
	private final Map<Pos, Boolean> parts = new HashMap<>();

	/**
	 * @param world   the one in which the player walks back
	 * @param to      the place on top of the pillar
	 * @param reached where else they can be
	 */
	WayBack(Grid world, Pos to, Plot plot, Predicate<Pos> reached) {
		this.world = world;
		this.to = to;
		this.plot = plot;
		this.reached = place -> place.equals(to) || reached.test(place);
	}

	/**
	 * Whether the player does not get back from there when that block is there. One right on top of the pillar cuts the way down as well when they can stand on
	 * it, as on a slab, because they could not take away the pillar under their feet any more.
	 */
	boolean isCut(Pos from, Pos block) {
		if (from.equals(to)) return false;
		if (plot.cells(block).getOrDefault(to, Cell.OPEN).top() > 0) return true;
		Set<Pos> room = starts.stream().filter(start -> start.around().has(from)).findFirst().orElseGet(() -> start(from)).room();
		if (room == null) return true;
		After then = after.computeIfAbsent(block, _ -> new After(world.with(plot.cells(block)), new ArrayList<>(), new ArrayList<>()));
		if (isAmong(then.open(), from)) return false;
		if (isAmong(then.cut(), from)) return true;
		if (plot.cells(block).keySet().stream().noneMatch(room::contains) && !parts.computeIfAbsent(block, _ -> WaysOut.parts(world, plot.cells(block), reached))) return false;
		boolean isCut = !PathFinder.find(then.world(), from, Goal.at(to)).found();
		// Whoever gets to a place from where the way is cut has none, either, and whoever gets there and back from where it is open has one.
		if (isCut) then.cut().add(Region.around(then.world(), from, Look.AROUND));
		else then.open().add(Region.around(then.world().andBack(), from, Look.AROUND));
		return isCut;
	}

	private static boolean isAmong(List<Region> parts, Pos place) {
		return parts.stream().anyMatch(part -> part.has(place));
	}

	private Start start(Pos from) {
		PathFinder.Result way = PathFinder.find(world, from, Goal.at(to));
		Set<Pos> room = null;
		if (way.found()) {
			room = new HashSet<>();
			Pos last = from;
			for (Pos next : way.steps()) {
				// Two blocks for the body where it is higher, and one more for a jump.
				int top = Math.max(last.y(), next.y()) + 2;
				for (int y = last.y(); y <= top; y++) room.add(new Pos(last.x(), y, last.z()));
				for (int y = next.y(); y <= top; y++) room.add(new Pos(next.x(), y, next.z()));
				last = next;
			}
		}
		Start start = new Start(Region.around(world.andBack(), from, Look.AROUND), room);
		starts.add(start);
		return start;
	}
}
