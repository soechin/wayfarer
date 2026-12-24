package wayfarer.core.marks;

import wayfarer.core.nav.Way;
import wayfarer.core.nav.Way.Spot;

import java.util.ArrayList;
import java.util.List;

/** The lights along the next steps of a walk. They go around corners in a curve, and up and down beside the edge of a block. */
public final class Trail {
	/** Design choice: enough to see where the walk turns next, without lights all over the view. Cost: the rest of a long way stays unseen. */
	public static final int STEPS = 10;
	/** Design choice: the last lights before the end of what is shown get smaller, so that it does not look like the goal. */
	private static final int FADING = 4;
	/** Design choice: a bit above the floor, so that no light is cut off by it. */
	static final double ABOVE_FLOOR = 0.14;
	/** Design choice: the part of a step in which the lights change their height, so that they stay out of the block at its edge. */
	private static final double SLOPE = 0.6;
	/** Design choice: three lights to a step, evenly spread, with a large one in its middle. */
	private static final double[] ALONG = {1 / 6.0, 1 / 2.0, 5 / 6.0};
	public static final int MOTES_PER_STEP = ALONG.length;
	/** Design choice: smaller than those of the {@link Beam}, because they are near the player. */
	private static final double LARGE = 0.7;
	private static final double SMALL = 0.45;

	private Trail() {
	}

	/** The lights from the step after the one reached last. The goal has none, because the {@link Beam} is there. */
	public static List<Mote> of(Way way) {
		List<Spot> ahead = way.ahead();
		boolean toGoal = ahead.getLast().equals(way.goal());
		int end = toGoal ? ahead.size() - 1 : ahead.size();
		List<Mote> motes = new ArrayList<>();
		for (int i = 1; i < end; i++) {
			Spot after = ahead.get(Math.min(i + 1, ahead.size() - 1));
			double fading = toGoal ? 1 : Math.min(1, (double) (end - i) / FADING);
			for (double along : ALONG) {
				motes.add(mote(ahead.get(i - 1), ahead.get(i), after, along, fading * (along == 0.5 ? LARGE : SMALL)));
			}
		}
		return motes;
	}

	/** @param along how far through the block of {@code at}, from the side of {@code before} at 0 to that of {@code after} at 1 */
	private static Mote mote(Spot before, Spot at, Spot after, double along, double size) {
		double down = Math.max(0, before.y() - at.y()) * (1 - smooth(along / SLOPE));
		double up = Math.max(0, after.y() - at.y()) * smooth((along - 1 + SLOPE) / SLOPE);
		return new Mote(curve(before.x(), at.x(), after.x(), along), at.y() + down + up + ABOVE_FLOOR,
			curve(before.z(), at.z(), after.z(), along), size);
	}

	/** From the middle between the first two to the middle between the last two, bent toward {@code at}: a quadratic Bezier curve. */
	private static double curve(double before, double at, double after, double along) {
		double back = 1 - along;
		return (before + at) / 2 * back * back + 2 * at * along * back + (at + after) / 2 * along * along;
	}

	/** From 0 to 1, slowly at both ends, and no farther. */
	private static double smooth(double part) {
		double p = Math.clamp(part, 0, 1);
		return p * p * (3 - 2 * p);
	}
}
