package wayfarer.core.nav;

import java.util.List;
import java.util.function.Predicate;

/** A route that a player follows who also goes other ways in between, as in a fight. */
public final class Guide {
	/** Derived: as far as a player gets in the second that a fight looks ahead when they sprint, 5.6 blocks, so that they do not slow down before it. */
	static final int AHEAD = 6;

	private final List<Pos> steps;

	/** @param steps the places to step on, at least one */
	public Guide(List<Pos> steps) {
		this.steps = steps;
	}

	public Pos end() {
		return steps.getLast();
	}

	/**
	 * The farthest place on it that the player gets to in a straight line from where they are, or the next one after the nearest.
	 *
	 * @param place where the player belongs in the grid, which may be in the air
	 */
	public Pos next(Ground ground, Pos place, double x, double z) {
		int nearest = 0;
		for (int i = 1; i < steps.size(); i++) {
			if (distance(steps.get(i), x, z) < distance(steps.get(nearest), x, z)) nearest = i;
		}
		Pos feet = ground.below(place);
		return steps.get(ahead(steps, nearest, to -> feet != null && ground.isClear(feet, x, z, to)));
	}

	/**
	 * The farthest of the {@link #AHEAD} steps after the one at {@code here} to which there is a straight way, or else the next one, whatever
	 * is in between.
	 *
	 * @param here the index of the step where the player is, or -1 before the first one
	 */
	static int ahead(List<Pos> steps, int here, Predicate<Pos> isStraight) {
		int next = Math.min(here + 1, steps.size() - 1);
		for (int i = Math.min(here + AHEAD, steps.size() - 1); i > next; i--) {
			if (isStraight.test(steps.get(i))) return i;
		}
		return next;
	}

	private static double distance(Pos step, double x, double z) {
		return Math.hypot(step.x() + 0.5 - x, step.z() + 0.5 - z);
	}
}
