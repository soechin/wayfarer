package wayfarer.core.building;

import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The part of a building on which a player works before they go on to the next one: what hangs together with a block, up to some distance from it and from
 * the ground to the top, such as a tree of an avenue, a piece of a long wall or a pier.
 */
public final class Stretch {
	/**
	 * Design choice: how far it goes from the block with which it begins, in blocks to each side. An ordinary house is one stretch like that. Estimated,
	 * not measured: to walk that far takes about as long as a small pillar that has to be placed and taken away once more. Cost: within it, the player still
	 * goes to and fro. Upward there is no end to it: whoever came down from a pier halfway would need the same pillar once more for the rest.
	 */
	static final int FAR = 16;

	private Stretch() {
	}

	/**
	 * The places of the building around one of them, which is among them.
	 *
	 * @param first where the first block has come
	 * @param isOf  whether a place is one of the building. Those that touch only at an edge or a corner hang together, too, as the leaves of a tree do
	 */
	public static Set<Pos> around(Pos first, Predicate<Pos> isOf) {
		Set<Pos> all = new HashSet<>(Set.of(first));
		Deque<Pos> row = new ArrayDeque<>(all);
		while (!row.isEmpty()) {
			Pos from = row.remove();
			for (int x : List.of(-1, 0, 1)) {
				for (int y : List.of(-1, 0, 1)) {
					for (int z : List.of(-1, 0, 1)) {
						Pos next = from.offset(x, y, z);
						if (isNear(first, next) && isOf.test(next) && all.add(next)) row.add(next);
					}
				}
			}
		}
		return all;
	}

	/** All of these places, each in the one part to which it belongs. Which parts a long wall falls into depends on the order of the places. */
	public static List<Set<Pos>> parts(Collection<Pos> places) {
		Set<Pos> left = new LinkedHashSet<>(places);
		List<Set<Pos>> parts = new ArrayList<>();
		while (!left.isEmpty()) {
			Set<Pos> part = around(left.iterator().next(), left::contains);
			left.removeAll(part);
			parts.add(part);
		}
		return parts;
	}

	/**
	 * The world as far as the stretch around that block goes at most. Whoever has to leave it to get from one side of the block to the other goes a long way round,
	 * such as down from one end of a bridge and up again at the other.
	 */
	public static Grid around(Grid world, Pos block) {
		return world.within(block.offset(-FAR, 0, -FAR), block.offset(FAR, 0, FAR));
	}

	/** Whether a place is so far from another one that the same stretch would not go on there. */
	public static boolean isFar(Pos from, Pos to) {
		return !isNear(from, to);
	}

	private static boolean isNear(Pos first, Pos next) {
		return Math.abs(next.x() - first.x()) <= FAR && Math.abs(next.z() - first.z()) <= FAR;
	}
}
