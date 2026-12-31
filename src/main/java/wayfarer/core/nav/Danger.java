package wayfarer.core.nav;

import java.util.Collection;
import java.util.List;

/**
 * How much more walking away from a place counts when there is danger beside it, so that a route keeps one block away
 * where it can and still goes past where there is no other way.
 */
public final class Danger {
	/**
	 * Where whoever slips dies: in lava, however deep below it is, in the void, or by the fall. What else hurts beside the way counts the same, such as
	 * fire, a cactus or dragon's breath. Design choice: rather walk 9 blocks more than pass one such block. Cost: detours, and a longer search. Measured on drawn ravines, ledges
	 * over lava and islands over the void (1,080 ways), against a rule that counted each drop 2 times: half as many steps from which a slip kills, ways 1%
	 * longer, and of 756 ways that were found, 5 longer ones are not within {@link PathFinder#MAX_VISITED} anymore, while 1 other is.
	 */
	private static final double DEADLY = 10;
	/**
	 * Where the fall hurts, but does not kill. Design choice: less than {@link #DEADLY}, because in the mountains there is such a drop beside many ways. Measured on
	 * a mountain, 3 instead of 2 hardly helps: 47% instead of 44% fewer steps beside danger, for longer routes. Cost: where the way around is longer by
	 * more steps than there are beside the drop, the route goes along it, and whoever is pushed there falls.
	 */
	private static final double HURTS = 2;
	/**
	 * Design choice: rather walk 50 blocks more than one where something that is no block hurts, see {@link Grid#hurts}, and still get through where there is no
	 * other way. Derived from the head of a dragon: it takes 10 health at once, and its breath 3 a second, which are 0.7 for each block (4.63 of 20 ticks). So one
	 * block at the head is as bad as 14 in the breath, and those count 5 times each ({@code Refuge}). Cost: where the way around
	 * leads through more than 10 blocks of breath for each one at the head, they pass the head.
	 */
	private static final double INSIDE = 50;
	private static final int[][] AROUND = {{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};

	private Danger() {
	}

	/** At least 1, which is no danger; the worst of what is around a player with the feet in {@code pos}. */
	public static double factor(Grid grid, Pos pos) {
		return factor(grid, pos, List.of());
	}

	/**
	 * The same once there are {@code guards} beside the floor. Whoever slips lands on them, so what is below does not matter there, however deep or hot
	 * it is, nor at the corner beside one. Something at the height of the body still does, such as lava that comes down there.
	 */
	public static double factor(Grid grid, Pos pos, Collection<Pos> guards) {
		if (grid.hurts(pos)) return INSIDE;
		double worst = 1;
		for (int[] side : AROUND) {
			int x = pos.x() + side[0];
			int z = pos.z() + side[1];
			boolean caught = !guards.isEmpty() && (guards.contains(new Pos(x, pos.y() - 1, pos.z())) || guards.contains(new Pos(pos.x(), pos.y() - 1, z)));
			worst = Math.max(worst, !caught ? beside(grid, x, pos.y(), z) : hurts(grid, x, pos.y(), z, 0) ? DEADLY : 1);
			if (worst == DEADLY) break;
		}
		return worst;
	}

	/** Whether that is as bad as it gets for a block of the way: whoever slips there dies, or gets into something that hurts, or is in that already. */
	public static boolean isDeadly(Grid grid, Pos pos) {
		return factor(grid, pos) >= DEADLY;
	}

	/** What makes a place {@link #isDeadly} that is so. */
	public static String deadly(Grid grid, Pos pos) {
		return "right beside " + (isBesideHarm(grid, pos) ? "something that hurts, such as lava or fire" : "a drop that kills");
	}

	/**
	 * Whether a player who stands with the feet in {@code pos} can slip into something that hurts without a deep fall. A drop does not count, however deep it
	 * is, so that they can stop and work on a narrow bridge or a roof: whoever stands still does not fall.
	 */
	public static boolean isBesideHarm(Grid grid, Pos pos) {
		if (grid.hurts(pos) || breathes(grid, pos.x(), pos.y(), pos.z())) return true;
		for (int[] side : AROUND) {
			if (hurts(grid, pos.x() + side[0], pos.y(), pos.z() + side[1], grid.mostDrop() + 1)) return true;
		}
		return false;
	}

	/**
	 * How bad it is for a body with the feet at that height to slip into the column at x and z, where 1 is no danger. What counts is how it ends, see
	 * {@link Fall#bottom}. Design choice: the leaf of a door in between does not count. Cost: a detour around a place whose only danger is behind a door.
	 */
	public static double beside(Grid grid, int x, int feet, int z) {
		if (breathes(grid, x, feet, z)) return DEADLY;
		double damage = Fall.damage(feet - Fall.bottom(grid, new Pos(x, feet, z), x, z), grid.mostDrop());
		return Fall.kills(damage) ? DEADLY : damage > 0 ? HURTS : 1;
	}

	/** Whether dragon's breath is there. It grows, too, so that a way right beside it would soon lead through it. */
	private static boolean breathes(Grid grid, int x, int feet, int z) {
		Fumes breath = grid.breath();
		return breath != Fumes.NONE && breath.reach(new Pos(x, feet, z));
	}

	/** Whether a body with the feet at that height gets into something that hurts in that column, down to so many blocks below the feet. */
	private static boolean hurts(Grid grid, int x, int feet, int z, int down) {
		if (grid.hurts(x, feet, z) || breathes(grid, x, feet, z)) return true;
		for (int y = feet + 1; y >= feet - down; y--) {
			Cell cell = grid.cell(x, y, z);
			if (cell.kind() == Cell.Kind.HARMFUL) return true;
			if (!cell.hasRoom() || cell.top() > 0) return false;
		}
		return false;
	}
}
