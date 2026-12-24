package wayfarer.core.nav;

import java.util.List;

/** A route that a player follows who also goes other ways in between, as in a fight. */
public final class Guide {
	/** Derived: as far as a player gets in the second that a fight looks ahead when they sprint, 5.6 blocks, so that they do not slow down before it. */
	private static final int AHEAD = 6;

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
		int after = Math.min(nearest + 1, steps.size() - 1);
		Pos feet = ground.below(place);
		if (feet == null) return steps.get(after);
		for (int i = Math.min(nearest + AHEAD, steps.size() - 1); i > after; i--) {
			if (ground.isClear(feet, x, z, steps.get(i))) return steps.get(i);
		}
		return steps.get(after);
	}

	private static double distance(Pos step, double x, double z) {
		return Math.hypot(step.x() + 0.5 - x, step.z() + 0.5 - z);
	}
}
