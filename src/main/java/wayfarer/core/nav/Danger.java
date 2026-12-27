package wayfarer.core.nav;

/**
 * How much more walking away from a place counts when there is danger beside it, so that a route keeps one block away
 * where it can and still goes past where there is no other way.
 */
public final class Danger {
	/**
	 * Design choice: rather walk 9 blocks more than pass one block beside something that hurts. Cost: detours around lava.
	 * Measured together with {@link #DEEP_DROP} in the Nether, caves and mountains: 69% fewer steps beside what hurts, 64%
	 * fewer beside a deep drop, and routes 1.8% longer.
	 */
	private static final double HURTS = 10;
	/**
	 * Design choice: less than {@link #HURTS}, because in the mountains there is a deep drop beside many ways. Measured on
	 * a mountain, 3 instead of 2 hardly helps: 47% instead of 44% fewer steps beside danger, for longer routes. Cost: where the way around is longer by
	 * more steps than there are beside the drop, the route goes along it, and whoever is pushed there falls.
	 */
	private static final double DEEP_DROP = 2;
	private static final int[][] AROUND = {{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};

	private Danger() {
	}

	/** At least 1, which is no danger; the worst of what is beside a player with the feet in {@code pos}. */
	public static double factor(Grid grid, Pos pos) {
		double worst = 1;
		for (int[] side : AROUND) {
			worst = Math.max(worst, beside(grid, pos.x() + side[0], pos.y(), pos.z() + side[1]));
			if (worst == HURTS) break;
		}
		return worst;
	}

	/** Whether there is something beside a player with the feet in {@code pos} that hurts whoever slips into it. */
	static boolean isBesideHarm(Grid grid, Pos pos) {
		return factor(grid, pos) == HURTS;
	}

	/**
	 * How bad it is for a body with the feet at that height to slip into the column at x and z, where 1 is no danger: what it gets
	 * into is the first block from the head down without room for it. Design choice: the leaf of a door in between does not count. Cost: a detour
	 * around a place whose only danger is behind a door.
	 */
	public static double beside(Grid grid, int x, int feet, int z) {
		for (int y = feet + 1; y >= feet - grid.mostDrop() - 1; y--) {
			Cell cell = grid.cell(x, y, z);
			if (cell.kind() == Cell.Kind.HARMFUL) return HURTS;
			if (!cell.hasRoom()) return 1;
		}
		return DEEP_DROP;
	}
}
