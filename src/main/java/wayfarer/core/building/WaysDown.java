package wayfarer.core.building;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** How a player who was stopped in the middle of a building gets down from it again. */
public final class WaysDown {
	/**
	 * Derived: so many blocks of a pillar the player takes away from its foot, with eyes 1.62 above the floor and a hand that gets 4.5 far. The rest of a higher
	 * one would stay up there, out of reach from below.
	 */
	private static final int IN_REACH = 7;

	private WaysDown() {
	}

	/**
	 * The pillars among the helper blocks that are still there over which the player gets down, the lowest first, each from its foot to its top: the one that
	 * they stand on, and one to whose top they get, but not to its foot and back without it, or that is too high to be taken away from its foot. Whoever jumped
	 * down beside a high one, where a fall does no harm, would get at the lowest blocks of it only. The others can be taken away from beside them, and so can
	 * one with something on it, such as a slab of the building: the player would stand on that, and stay up when the pillar goes. What is left of a pillar with
	 * nothing below leads nowhere: it ends in the air.
	 *
	 * @param world  as it is, with these blocks
	 * @param blocks the helper blocks
	 * @param place  where the player stands
	 */
	public static List<List<Pos>> pillars(Grid world, Collection<Pos> blocks, Pos place) {
		Set<Pos> there = new HashSet<>(blocks);
		Grid bare = without(world, there);
		LinkedList<List<Pos>> pillars = new LinkedList<>();
		Pos from = place;
		while (true) {
			Pos at = from;
			Grid now = without(world, pillars.stream().flatMap(List::stream).collect(Collectors.toSet()));
			List<Pos> next = there.stream().filter(block -> !there.contains(block.up(1))).sorted(Pos.UPWARD.reversed()).map(top -> column(there, top))
				.filter(column -> isWayDown(now, bare, at, column)).findFirst().orElse(null);
			if (next == null) return pillars;
			pillars.addFirst(next);
			next.forEach(there::remove);
			from = next.getFirst();
		}
	}

	private static Grid without(Grid world, Set<Pos> blocks) {
		return world.with(blocks.stream().collect(Collectors.toMap(Function.identity(), _ -> Cell.OPEN)));
	}

	private static List<Pos> column(Set<Pos> blocks, Pos top) {
		return Stream.iterate(top, blocks::contains, block -> block.down(1)).sorted(Pos.UPWARD).toList();
	}

	private static boolean isWayDown(Grid now, Grid bare, Pos at, List<Pos> column) {
		Pos top = column.getLast().up(1);
		Pos foot = column.getFirst();
		if (now.floor(top) > top.y() || !bare.standable(foot)) return false;
		return top.equals(at) || leads(now, at, top) && (column.size() > IN_REACH || !(leads(bare, at, foot) && leads(bare, foot, at)));
	}

	private static boolean leads(Grid grid, Pos from, Pos to) {
		return PathFinder.find(grid, from, Goal.at(to)).found();
	}
}
