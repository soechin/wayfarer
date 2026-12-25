package wayfarer.core.marks;

import wayfarer.core.nav.Way;
import wayfarer.core.nav.Way.Spot;

import java.util.ArrayList;
import java.util.List;

/**
 * The line on the floor along the next steps of a walk. It goes around corners in a curve, and up and down beside the edge of a block. Both of
 * its ends fade and move along with the player, so that nothing of it appears or goes away at once.
 */
public final class Trail {
	/** Design choice: enough to see where the walk turns next, without a line all over the view. Cost: the rest of a long way stays unseen. */
	public static final int STEPS = 10;
	/** Design choice: how many of the last steps fade, so that the end of what is shown does not look like the goal. */
	private static final double FADING = 4;
	/** Design choice: how many steps before the player the line begins, and in how many more it gets its full strength. */
	private static final double GAP = 0.5;
	/** Design choice: one of the 16 pixels of a block above the floor, so that the floor does not show through it from afar. */
	static final double ABOVE_FLOOR = 1 / 16.0;
	/** Design choice: the part of a step in which the line changes its height, so that it stays out of the block at its edge. */
	private static final double SLOPE = 0.6;
	/** Design choice: half of the width, which is two of the 16 pixels of a block. */
	static final double HALF_WIDTH = 1 / 16.0;
	/** Design choice: how many pieces a step has, so that a corner looks round. An even number, because the line begins and ends in the middle of a step. */
	static final int PIECES = 8;

	/**
	 * Where one piece of the line ends and the next one begins.
	 *
	 * @param x        in the middle of the line, as are {@code y} and {@code z}
	 * @param sideX    from the middle to one side of the line; the other side is as far away in the opposite direction
	 * @param strength from 0 for what cannot be seen to 1
	 */
	public record Slice(double x, double y, double z, double sideX, double sideZ, double strength) {
	}

	private Trail() {
	}

	/** The line for a player whose feet are at this position. It ends before the block of the goal, which has a mark of its own. */
	public static List<Slice> of(Way way, double x, double y, double z) {
		List<Spot> ahead = way.ahead();
		List<Slice> slices = new ArrayList<>();
		if (ahead.size() < 2) return slices;
		double come = come(ahead.get(0), ahead.get(1), x, y, z);
		// To the side of the block of the goal, or to the middle of the last step.
		int end = ahead.getLast().equals(way.goal()) ? (ahead.size() - 1) * PIECES : ahead.size() * PIECES - PIECES / 2;
		Slice last = null;
		for (int piece = PIECES / 2; piece <= end; piece++) {
			int step = piece / PIECES;
			double along = (double) piece / PIECES - step;
			Spot at = ahead.get(step);
			Spot before = step > 0 ? ahead.get(step - 1) : opposite(at, ahead.get(1));
			Spot after = step + 1 < ahead.size() ? ahead.get(step + 1) : opposite(at, before);
			last = slice(before, at, after, along, strength(step + along - 0.5 - come), last);
			slices.add(last);
		}
		return slices;
	}

	/** How far the player is from the step reached last to the next one: from 0 to 1, or less than 0 when they are not quite at the former yet. */
	private static double come(Spot reached, Spot next, double x, double y, double z) {
		double toX = next.x() - reached.x();
		double toY = next.y() - reached.y();
		double toZ = next.z() - reached.z();
		double length = toX * toX + toY * toY + toZ * toZ;
		if (length == 0) return 0;
		return Math.clamp(((x - reached.x()) * toX + (y - reached.y()) * toY + (z - reached.z()) * toZ) / length, -GAP, 1);
	}

	/** @param steps how many steps before the player */
	private static double strength(double steps) {
		return Math.min(part((steps - GAP) / GAP), part((STEPS - 1 - steps) / FADING));
	}

	/** @param along how far through the block of {@code at}, from the side of {@code before} at 0 to that of {@code after} at 1 */
	private static Slice slice(Spot before, Spot at, Spot after, double along, double strength, Slice last) {
		double down = Math.max(0, before.y() - at.y()) * (1 - smooth(along / SLOPE));
		double up = Math.max(0, after.y() - at.y()) * smooth((along - 1 + SLOPE) / SLOPE);
		double towardX = (at.x() - before.x()) * (1 - along) + (after.x() - at.x()) * along;
		double towardZ = (at.z() - before.z()) * (1 - along) + (after.z() - at.z()) * along;
		double length = Math.hypot(towardX, towardZ);
		// Straight up or down it stays as wide as it was before.
		double sideX = length > 0 ? -towardZ / length * HALF_WIDTH : last == null ? HALF_WIDTH : last.sideX();
		double sideZ = length > 0 ? towardX / length * HALF_WIDTH : last == null ? 0 : last.sideZ();
		return new Slice(curve(before.x(), at.x(), after.x(), along), at.y() + down + up + ABOVE_FLOOR,
			curve(before.z(), at.z(), after.z(), along), sideX, sideZ, strength);
	}

	/** The place on the other side of {@code at}, as if the walk went straight on there. */
	private static Spot opposite(Spot at, Spot other) {
		return new Spot(2 * at.x() - other.x(), at.y(), 2 * at.z() - other.z());
	}

	/** From the middle between the first two to the middle between the last two, bent toward {@code at}: a quadratic Bezier curve. */
	private static double curve(double before, double at, double after, double along) {
		double back = 1 - along;
		return (before + at) / 2 * back * back + 2 * at * along * back + (at + after) / 2 * along * along;
	}

	/** From 0 to 1, slowly at both ends, and no farther. */
	private static double smooth(double value) {
		double p = part(value);
		return p * p * (3 - 2 * p);
	}

	private static double part(double value) {
		return Math.clamp(value, 0, 1);
	}
}
