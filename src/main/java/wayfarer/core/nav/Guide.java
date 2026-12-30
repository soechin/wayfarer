package wayfarer.core.nav;

import java.util.List;
import java.util.function.Predicate;

/** A route that a player follows who also goes other ways in between, as in a fight. */
public final class Guide {
	private final List<Pos> steps;
	private final int most;

	/**
	 * @param steps the places to step on, at least one
	 * @param most  how many of them to look ahead
	 */
	public Guide(List<Pos> steps, int most) {
		this.steps = steps;
		this.most = most;
	}

	public Pos end() {
		return steps.getLast();
	}

	/**
	 * The farthest place on it that the player gets to in a straight line from where they are. When they get to none after the nearest, it is the nearest for one
	 * who is beside the route and gets there, as after a push onto higher ground, and else the one after it.
	 *
	 * @param place where the player belongs in the grid, which may be in the air
	 */
	public Pos next(Ground ground, Pos place, double x, double z) {
		int nearest = 0;
		for (int i = 1; i < steps.size(); i++) {
			if (distance(steps.get(i), x, z) < distance(steps.get(nearest), x, z)) nearest = i;
		}
		Pos feet = ground.below(place);
		Predicate<Pos> isClear = to -> feet != null && ground.isClear(feet, x, z, to);
		Pos next = steps.get(ahead(steps, nearest, most, isClear));
		Pos back = steps.get(nearest);
		return !back.equals(feet) && !isClear.test(next) && isClear.test(back) ? back : next;
	}

	/**
	 * The farthest of the {@code most} steps after the one at {@code here} to which there is a straight way, or else the next one, whatever
	 * is in between.
	 *
	 * @param here the index of the step where the player is, or -1 before the first one
	 */
	static int ahead(List<Pos> steps, int here, int most, Predicate<Pos> isStraight) {
		int next = Math.min(here + 1, steps.size() - 1);
		for (int i = Math.min(here + most, steps.size() - 1); i > next; i--) {
			if (isStraight.test(steps.get(i))) return i;
		}
		return next;
	}

	private static double distance(Pos step, double x, double z) {
		return Math.hypot(step.x() + 0.5 - x, step.z() + 0.5 - z);
	}
}
