package wayfarer.core.sailing;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * How somebody on the shore gets the boat back that they have broken: what it drops falls into the water and floats away, so they swim to it and then ashore again.
 */
public final class SwimOut {
	/**
	 * Derived: an item starts with at most 0.1 blocks a tick to each side and keeps 0.97 of that in water, so it gets at most 4.7 blocks away (vanilla: the constructor
	 * of {@code ItemEntity}, {@code ItemEntity.setUnderwaterMovement} and {@code Entity.getAirDrag}). To swim 6 blocks takes 61 ticks, see
	 * {@link wayfarer.core.nav.Swimmer}. Design choice: the rest is for whoever is pushed away meanwhile. Cost: one who gets there no more swims on for 2 seconds.
	 */
	public static final int MAX_TICKS = 5 * WaitLimits.SECOND;
	/** Derived: nobody swims farther in {@link #MAX_TICKS}. */
	private static final int FARTHEST = 10;
	/** Design choice: how far apart the places are at which a straight way is looked at, in blocks. It is less than the body is wide, so nothing is missed. */
	private static final double STEP = 0.25;

	/** A place over the water, whatever the height. */
	public record At(double x, double z) {
		private double distance(At other) {
			return Math.hypot(other.x - x, other.z - z);
		}
	}

	private SwimOut() {
	}

	/**
	 * Where to swim straight to next to get to something that floats, or null when no way there and back is known. That is the middle of the block that it is in, from
	 * where they reach it wherever it is in there, or of one on the shortest way there when a corner is in between. Nothing but water that carries a boat, or ground
	 * beside it to walk on, is on the way.
	 *
	 * @param y the height of the water block
	 */
	public static At toward(Waters waters, Grid land, At from, At item, int y) {
		return steps(waters, land, new Pos(block(item.x), y, block(item.z))).entrySet().stream().filter(on -> isOpen(waters, land, from, middle(on.getKey()), y))
			.min(Comparator.comparingDouble(on -> on.getValue() + from.distance(middle(on.getKey())))).map(on -> middle(on.getKey())).orElse(null);
	}

	/** How many blocks it is from there to each one around it. */
	private static Map<Pos, Integer> steps(Waters waters, Grid land, Pos goal) {
		Map<Pos, Integer> steps = new LinkedHashMap<>();
		if (!isOpen(waters, land, goal)) return steps;
		Deque<Pos> next = new ArrayDeque<>();
		steps.put(goal, 0);
		next.add(goal);
		while (!next.isEmpty()) {
			Pos at = next.remove();
			int far = steps.get(at) + 1;
			for (Pos beside : at.beside()) {
				if (far > FARTHEST || steps.containsKey(beside) || !isOpen(waters, land, beside)) continue;
				steps.put(beside, far);
				next.add(beside);
			}
		}
		return steps;
	}

	/** Whether the body has room on the whole straight way. */
	private static boolean isOpen(Waters waters, Grid land, At from, At to, int y) {
		int steps = Math.max(1, (int) Math.ceil(from.distance(to) / STEP));
		for (int i = 0; i <= steps; i++) {
			if (!fits(waters, land, from.x + (to.x - from.x) * i / steps, from.z + (to.z - from.z) * i / steps, y)) return false;
		}
		return true;
	}

	private static boolean fits(Waters waters, Grid land, double x, double z, int y) {
		for (int atX = block(x - Body.HALF_WIDTH); atX <= block(x + Body.HALF_WIDTH); atX++) {
			for (int atZ = block(z - Body.HALF_WIDTH); atZ <= block(z + Body.HALF_WIDTH); atZ++) {
				if (!isOpen(waters, land, new Pos(atX, y, atZ))) return false;
			}
		}
		return true;
	}

	/** Whether somebody can swim or walk over that. The lily pads that a boat breaks are in the way of who swims. */
	private static boolean isOpen(Waters waters, Grid land, Pos at) {
		return waters.at(at) == Water.OPEN || land.standable(at.up(1)) || land.standable(at);
	}

	private static At middle(Pos at) {
		return new At(at.x() + 0.5, at.z() + 0.5);
	}

	private static int block(double at) {
		return (int) Math.floor(at);
	}
}
