package wayfarer.core.nav;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * The way out of a bubble column, which carries whoever is in it up or down, faster than they swim: to the nearest side that they get out at, at
 * the height where they are. No route leads through one, and none begins there, because nobody can say how high the player is when it is found.
 */
public final class Bubbles {
	/** Vanilla: by so little the box is smaller that has to touch a block to be in it ({@code Entity.checkInsideBlocks}, 1.0E-5F). */
	private static final double INSIDE = 1e-5;

	private Bubbles() {
	}

	/** Whether a part of the body is in one, which is enough to be carried (vanilla {@code BubbleColumnBlock.entityInside}). */
	public static boolean hold(Grid grid, Motion m) {
		for (int x = block(m.x(), -Body.HALF_WIDTH + INSIDE); x <= block(m.x(), Body.HALF_WIDTH - INSIDE); x++) {
			for (int z = block(m.z(), -Body.HALF_WIDTH + INSIDE); z <= block(m.z(), Body.HALF_WIDTH - INSIDE); z++) {
				if (lowest(grid, m, x, z) != null) return true;
			}
		}
		return false;
	}

	/**
	 * What to do to get out, for a player whom one holds; or null while there is no way out at this height, as in a water elevator between two
	 * floors.
	 */
	public static Walker.Move out(Grid grid, Motion m) {
		Pos feet = m.feet();
		Pos from = lowest(grid, m, feet.x(), feet.z());
		// Beside the column, the whole body is out of it in the middle of the block.
		Pos to = from == null ? feet : way(grid, from);
		if (to == null) return null;
		float yaw = Walker.yaw(m.toMiddleX(to, Gap.WHOLE), m.toMiddleZ(to, Gap.WHOLE));
		return new Walker.Move(Walker.State.WALKING, yaw, Keys.FORWARD, true);
	}

	/** The lowest block of a column that the body reaches into there, or null. */
	private static Pos lowest(Grid grid, Motion m, int x, int z) {
		for (int y = block(m.y(), INSIDE); y <= block(m.y(), Body.HEIGHT - INSIDE); y++) {
			if (isColumn(grid, new Pos(x, y, z))) return new Pos(x, y, z);
		}
		return null;
	}

	/** The first block on the way from there to the nearest side of the columns that the player gets out at, or null. */
	private static Pos way(Grid grid, Pos from) {
		record Reached(Pos pos, Pos first) {
		}

		Deque<Reached> open = new ArrayDeque<>();
		Set<Pos> seen = new HashSet<>();
		open.add(new Reached(from, null));
		seen.add(from);
		while (!open.isEmpty()) {
			Reached at = open.poll();
			for (Pos side : at.pos().beside()) {
				if (!seen.add(side)) continue;
				Pos first = at.first() == null ? side : at.first();
				if (grid.swims(side) || grid.standable(side) || Swim.shore(grid, at.pos(), side) != null) return first;
				if (isColumn(grid, side)) open.add(new Reached(side, first));
			}
		}
		return null;
	}

	private static boolean isColumn(Grid grid, Pos p) {
		return grid.cell(p).kind() == Cell.Kind.BUBBLES;
	}

	private static int block(double at, double offset) {
		return (int) Math.floor(at + offset);
	}
}
