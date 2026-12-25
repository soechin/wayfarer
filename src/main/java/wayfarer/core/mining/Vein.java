package wayfarer.core.mining;

import wayfarer.core.nav.Pos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Finds the blocks of one kind that are connected. */
public final class Vein {
	/**
	 * Design choice: more than one call digs, so that all of a vein or a tree is known from the start. Vanilla: the trunk of the highest tree has
	 * 4 * 31 logs ({@code worldgen/feature/mega_jungle_tree.json}: base_height 10, height_rand_a 2, height_rand_b 19). Cost: of a wood whose
	 * trees touch each other, or of such a tree with many branches, the rest takes another call.
	 */
	static final int MAX_BLOCKS = 256;

	private Vein() {
	}

	/**
	 * The block at {@code start} and all that are connected with it, the nearest steps first. Design choice: blocks that touch only at an edge or a corner
	 * are connected, too, because the branches of trees go up like that, and so do the ends of many veins. Cost: two trees whose logs touch are one.
	 *
	 * @param more where others were that belong to it whether they are connected or not: what was in between can be gone by now
	 * @param same whether the block there is of the same kind
	 */
	public static List<Pos> around(Pos start, List<Pos> more, Predicate<Pos> same) {
		Set<Pos> found = new LinkedHashSet<>(Set.of(start));
		Deque<Pos> ahead = new ArrayDeque<>(found);
		Deque<Pos> apart = new ArrayDeque<>(more);
		while (!ahead.isEmpty() || !apart.isEmpty()) {
			List<Pos> next = ahead.isEmpty() ? List.of(apart.remove()) : touching(ahead.remove());
			for (Pos pos : next) {
				if (found.size() == MAX_BLOCKS) return List.copyOf(found);
				if (!found.contains(pos) && same.test(pos)) {
					found.add(pos);
					ahead.add(pos);
				}
			}
		}
		return List.copyOf(found);
	}

	/** The 26 blocks around it, and the block itself. */
	private static List<Pos> touching(Pos pos) {
		List<Pos> all = new ArrayList<>();
		for (int y = -1; y <= 1; y++) {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) all.add(pos.offset(x, y, z));
			}
		}
		return all;
	}
}
