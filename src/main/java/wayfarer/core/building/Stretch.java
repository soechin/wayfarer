package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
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

	private static boolean isNear(Pos first, Pos next) {
		return Math.abs(next.x() - first.x()) <= FAR && Math.abs(next.z() - first.z()) <= FAR;
	}
}
