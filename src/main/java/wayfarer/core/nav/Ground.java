package wayfarer.core.nav;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** What a player gets to who moves freely, rather than along a route: the columns of blocks around them. */
public final class Ground {
	/** What is in a column for a player beside it. */
	enum Side {
		/** They walk or fall onto it. */
		FREE,
		/** They have to jump onto it. */
		CLIMB,
		/** It holds them up. */
		WALL,
		/** They do not go into it, although it does not hurt them: water, a cobweb or a fence. */
		AVOIDED,
		/** They must not get into it: something that hurts, or a deep drop. */
		DANGER
	}

	/**
	 * @param feet  where their feet are in the column, or null when they do not get there
	 * @param floor how high their feet are then; without end for a wall, and without end below them for danger and what they avoid
	 */
	record Column(Side side, Pos feet, double floor) {
	}

	private record Way(Pos from, int x, int z) {
	}

	/** Small enough that a body that stands exactly at a wall does not touch it because of rounding. */
	private static final double EPSILON = 1e-6;
	/** Design choice: closer together than the body is wide, so that nothing is missed in between. */
	private static final double SAMPLE = 0.5;

	private static final Column WALL = new Column(Side.WALL, null, Double.POSITIVE_INFINITY);
	private static final Column AVOIDED = new Column(Side.AVOIDED, null, Double.NEGATIVE_INFINITY);
	private static final Column DANGER = new Column(Side.DANGER, null, Double.NEGATIVE_INFINITY);

	private final Grid grid;
	private final Map<Way, Column> known = new HashMap<>();

	public Ground(Grid grid) {
		this.grid = grid;
	}

	/** The place below feet that are in the air, or null when it is too far down. */
	Pos below(Pos feet) {
		for (int down = 0; down <= Body.MAX_DROP; down++) {
			if (grid.place(feet.down(down)) != null) return feet.down(down);
		}
		return null;
	}

	Column column(Pos feet, int x, int z) {
		return known.computeIfAbsent(new Way(feet, x, z), way -> find(way.from(), x, z));
	}

	private Column find(Pos feet, int x, int z) {
		Place from = grid.place(feet);
		if (feet.x() == x && feet.z() == z) return new Column(Side.FREE, feet, from.floor());
		int y = feet.y();
		for (Pos pos = new Pos(x, Moves.highest(from), z); pos.y() >= y - Body.MAX_DROP - 1; pos = pos.down(1)) {
			Cell in = grid.cell(pos);
			Place to = Place.of(pos, in, grid.cell(pos.down(1)));
			if (to != null) {
				double step = Moves.step(from, to);
				if (!Double.isNaN(step) && grid.open(Moves.room(from, to))) return new Column(step > Body.STEP_HEIGHT ? Side.CLIMB : Side.FREE, pos, to.floor());
			}
			if (pos.y() <= y + 1 && in.kind() != Cell.Kind.OPEN) return in.top() > 0 ? WALL : isHarmful(in) ? DANGER : AVOIDED;
		}
		return DANGER;
	}

	/** Whether it hurts, as far as that is known. */
	private static boolean isHarmful(Cell cell) {
		return cell.kind() == Cell.Kind.HARMFUL || cell.kind() == Cell.Kind.UNLOADED;
	}

	/** Whether a body gets straight from there to the middle of {@code to} without touching a wall or danger on the way. */
	boolean isClear(Pos feet, double x, double z, Pos to) {
		double toX = to.x() + 0.5;
		double toZ = to.z() + 0.5;
		int samples = (int) Math.ceil(Math.hypot(toX - x, toZ - z) / SAMPLE);
		Pos at = feet;
		for (int i = 1; i <= samples; i++) {
			double midX = x + (toX - x) * i / samples;
			double midZ = z + (toZ - z) * i / samples;
			Pos now = at;
			if (Stream.of(Side.WALL, Side.AVOIDED, Side.DANGER).anyMatch(side -> touches(now, midX, midZ, side))) return false;
			at = column(at, (int) Math.floor(midX), (int) Math.floor(midZ)).feet();
		}
		return at.y() == to.y();
	}

	/** Whether a part of the body whose middle is there, and that comes from {@code feet}, is over a column like that. */
	boolean touches(Pos feet, double x, double z, Side side) {
		return under(feet, x, z).anyMatch(column -> column.side() == side);
	}

	/** Whether that body runs into something there when its feet are at height {@code y}. */
	boolean isBlocked(Pos feet, double x, double z, double y) {
		return under(feet, x, z).anyMatch(column -> column.floor() > y + EPSILON);
	}

	/** How high the floor is on which that body lands from height {@code y}. */
	double floor(Pos feet, double x, double z, double y) {
		return under(feet, x, z).mapToDouble(Column::floor).filter(floor -> floor <= y + EPSILON).max().orElse(Double.NEGATIVE_INFINITY);
	}

	private Stream<Column> under(Pos feet, double x, double z) {
		return IntStream.rangeClosed(first(x), last(x)).boxed().flatMap(cx -> IntStream.rangeClosed(first(z), last(z)).mapToObj(cz -> column(feet, cx, cz)));
	}

	/** Which part of that body is over danger or something else that they do not go into, from 0 to 1. */
	double danger(Pos feet, double x, double z) {
		return over(feet, x, z, Set.of(Side.AVOIDED, Side.DANGER));
	}

	/** Which part of that body is over columns like these, from 0 to 1. */
	private double over(Pos feet, double x, double z, Set<Side> sides) {
		double area = 0;
		for (int cx = first(x); cx <= last(x); cx++) {
			for (int cz = first(z); cz <= last(z); cz++) {
				if (sides.contains(column(feet, cx, cz).side())) area += overlap(x, cx) * overlap(z, cz);
			}
		}
		return area;
	}

	/**
	 * Which part of a body that is thrown from there comes over danger at most, from 0 to 1, and all of it when its middle does. A wall stops it, and
	 * so do water and a fence. Above a deep drop it is too late.
	 *
	 * @param feet   where the feet are, also in the air
	 * @param toX    how far it is thrown along x for each block
	 * @param toZ    the same along z
	 * @param blocks how far it is thrown
	 */
	public double dangerWhenThrown(Pos feet, double x, double z, double toX, double toZ, int blocks) {
		Pos at = below(feet);
		double danger = 0;
		for (int far = 1; far <= blocks && at != null; far++) {
			double byX = x + far * toX;
			double byZ = z + far * toZ;
			Column under = column(at, (int) Math.floor(byX), (int) Math.floor(byZ));
			danger = Math.max(danger, under.side() == Side.DANGER ? 1 : over(at, byX, byZ, Set.of(Side.DANGER)));
			at = under.feet();
		}
		return danger;
	}

	/** Where the feet of a body are that goes on to there from the block beside it, also in the air, or null when it does not get there. */
	public Pos onward(Pos feet, double x, double z) {
		Pos from = below(feet);
		return from == null ? null : column(from, (int) Math.floor(x), (int) Math.floor(z)).feet();
	}

	private static int first(double middle) {
		return (int) Math.floor(middle - Body.HALF_WIDTH + EPSILON);
	}

	private static int last(double middle) {
		return (int) Math.floor(middle + Body.HALF_WIDTH - EPSILON);
	}

	/** Which part of the width of the body is in that block. */
	private static double overlap(double middle, int block) {
		return (Math.min(middle + Body.HALF_WIDTH, block + 1) - Math.max(middle - Body.HALF_WIDTH, block)) / (2 * Body.HALF_WIDTH);
	}
}
