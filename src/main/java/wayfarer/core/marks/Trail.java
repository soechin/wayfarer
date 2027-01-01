package wayfarer.core.marks;

import wayfarer.core.nav.Way;
import wayfarer.core.nav.Way.Spot;

import java.util.ArrayList;
import java.util.List;

/**
 * The line on the floor along the rest of a walk. It goes around corners in a curve, and up and down beside the edge of a block. Its beginning
 * fades and moves along with the player, so that nothing of it goes away at once. Near the player it lies on the floor. From afar that would be
 * thinner than a pixel and flicker, so there it stands up to face them, and gets wider.
 */
public final class Trail {
	/**
	 * Design choice: how many steps before the player the line begins, and in how many more it gets its full strength. Cost: on the last step to the
	 * goal there is no line any more, only the mark of the goal.
	 */
	private static final double GAP = 0.5;
	/** Design choice: one of the 16 pixels of a block above the floor, so that the floor does not show through it from afar. Cost: from close by it hovers. */
	static final double ABOVE_FLOOR = 1 / 16.0;
	/**
	 * Design choice: the part of a step in which the line changes its height, so that it stays out of the block at its edge. Cost: beside the edge it
	 * hangs in the air.
	 */
	private static final double SLOPE = 0.6;
	/** Design choice: half of the width, which is one of the 16 pixels of a block. Cost: on a floor of a similar color it is easily overlooked. */
	static final double HALF_WIDTH = 1 / 32.0;
	/**
	 * Design choice: half of the least width, for each block of distance. Derived: this is 1.5 pixels of a screen with 1080 of them from top to
	 * bottom, at the vanilla field of view of 70 degrees: 1.5 / 1080 * tan(35°). So the line gets wider from 32 blocks on. Cost: with fewer than 720
	 * pixels it is thinner than one and flickers.
	 */
	static final double HALF_LEAST_WIDTH = 0.00097;
	/** Design choice: how far away the line begins to stand up, in blocks, and in how many more it faces the player. Cost: in between it looks twisted. */
	static final double FLAT = 4;
	static final double STANDING_UP = 4;
	/**
	 * Design choice: how many pieces a step has, so that a corner looks round. An even number, because the line begins in the middle of a step.
	 * Cost: so many shapes to draw for each step before the player and at each corner.
	 */
	static final int PIECES = 8;
	/** Derived: the line has its full strength 2 * {@link #GAP} before the player, who is at most one step farther than the one reached last. */
	private static final int NEXT_STEPS = 3;

	/**
	 * Where one piece of the line ends and the next one begins.
	 *
	 * @param middle   of the line
	 * @param side     from the middle to one side of the line; the other side is as far away in the opposite direction
	 * @param strength from 0 for what cannot be seen to 1
	 * @param sprint   from 0 for where the player walks, or is not yet about to sprint, to 1 for where they sprint now
	 */
	public record Slice(Vector middle, Vector side, double strength, double sprint) {
	}

	/** A place in the world, or a way from one to another. */
	public record Vector(double x, double y, double z) {
		Vector plus(Vector other) {
			return new Vector(x + other.x, y + other.y, z + other.z);
		}

		Vector minus(Vector other) {
			return plus(other.times(-1));
		}

		Vector times(double factor) {
			return new Vector(x * factor, y * factor, z * factor);
		}

		double dot(Vector other) {
			return x * other.x + y * other.y + z * other.z;
		}

		/** At right angles to both. */
		Vector cross(Vector other) {
			return new Vector(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x);
		}

		double length() {
			return Math.sqrt(dot(this));
		}

		/** With this length, or {@code otherwise} when it leads nowhere. */
		Vector withLength(double wanted, Vector otherwise) {
			double length = length();
			return length > 0 ? times(wanted / length) : otherwise;
		}
	}

	private Trail() {
	}

	/**
	 * The line for a player with their feet and eyes at these places. It ends before the block of the goal, which has a mark of its own, or at the
	 * last step that is known.
	 */
	public static List<Slice> of(Way way, Vector feet, Vector eyes) {
		List<Spot> ahead = way.ahead();
		if (ahead.size() < 2) return List.of();
		double come = come(vector(ahead.get(0)), vector(ahead.get(1)), feet);
		// To the side of the block of the goal, or to the middle of the last step.
		int end = ahead.getLast().equals(way.goal()) ? (ahead.size() - 1) * PIECES : ahead.size() * PIECES - PIECES / 2;
		List<Slice> flat = new ArrayList<>();
		for (int piece = PIECES / 2; piece <= end; piece++) {
			int step = piece / PIECES;
			double along = (double) piece / PIECES - step;
			Spot at = ahead.get(step);
			Spot before = step > 0 ? ahead.get(step - 1) : opposite(at, ahead.get(1));
			Spot after = step + 1 < ahead.size() ? ahead.get(step + 1) : opposite(at, before);
			// Straight on, one piece is enough for a step, but for the one in which the player stops sprinting.
			if (step >= NEXT_STEPS && step != way.sprinted() && along > 0 && piece < end && isStraight(before, at, after)) continue;
			Slice slice = slice(before, at, after, along, flat.isEmpty() ? new Vector(1, 0, 0) : flat.getLast().side());
			double from = step + along - 0.5;
			flat.add(new Slice(slice.middle(), slice.side(), part((from - come - GAP) / GAP), part((way.sprinted() - from) / GAP)));
		}
		List<Slice> slices = new ArrayList<>();
		for (int i = 0; i < flat.size(); i++) {
			Vector toward = flat.get(Math.min(i + 1, flat.size() - 1)).middle().minus(flat.get(Math.max(i - 1, 0)).middle());
			slices.add(facing(flat.get(i), toward, eyes, i == 0 ? flat.getFirst().side() : slices.getLast().side()));
		}
		return slices;
	}

	/** How far the player is from the step reached last to the next one: from 0 to 1, or less than 0 when they are not quite at the former yet. */
	private static double come(Vector reached, Vector next, Vector feet) {
		Vector step = next.minus(reached);
		double length = step.dot(step);
		return length == 0 ? 0 : Math.clamp(feet.minus(reached).dot(step) / length, -GAP, 1);
	}

	private static boolean isStraight(Spot before, Spot at, Spot after) {
		return opposite(at, before).equals(after) && before.y() == at.y();
	}

	/**
	 * A slice that lies on the floor, in its full strength.
	 *
	 * @param along how far through the block of {@code at}, from the side of {@code before} at 0 to that of {@code after} at 1
	 * @param last  the side of the slice before, which straight up or down it keeps
	 */
	private static Slice slice(Spot before, Spot at, Spot after, double along, Vector last) {
		double down = Math.max(0, before.y() - at.y()) * (1 - smooth(along / SLOPE));
		double up = Math.max(0, after.y() - at.y()) * smooth((along - 1 + SLOPE) / SLOPE);
		double towardX = (at.x() - before.x()) * (1 - along) + (after.x() - at.x()) * along;
		double towardZ = (at.z() - before.z()) * (1 - along) + (after.z() - at.z()) * along;
		Vector middle = new Vector(curve(before.x(), at.x(), after.x(), along), at.y() + down + up + ABOVE_FLOOR, curve(before.z(), at.z(), after.z(), along));
		return new Slice(middle, new Vector(-towardZ, 0, towardX).withLength(1, last), 1, 0);
	}

	/**
	 * The slice as wide as it has to be, and turned to the eyes if it is far away from them.
	 *
	 * @param toward where the line goes there
	 * @param last   the side of the slice before, so that the line does not twist between them
	 */
	private static Slice facing(Slice flat, Vector toward, Vector eyes, Vector last) {
		Vector toEyes = eyes.minus(flat.middle());
		double distance = toEyes.length();
		Vector across = toward.cross(toEyes).withLength(1, flat.side());
		if (across.dot(last) < 0) across = across.times(-1);
		double standing = smooth((distance - FLAT) / STANDING_UP);
		Vector side = flat.side().times(1 - standing).plus(across.times(standing));
		return new Slice(flat.middle(), side.withLength(Math.max(HALF_WIDTH, distance * HALF_LEAST_WIDTH), last), flat.strength(), flat.sprint());
	}

	/** The place on the other side of {@code at}, as if the walk went straight on there. */
	private static Spot opposite(Spot at, Spot other) {
		return new Spot(2 * at.x() - other.x(), at.y(), 2 * at.z() - other.z());
	}

	private static Vector vector(Spot spot) {
		return new Vector(spot.x(), spot.y(), spot.z());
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
