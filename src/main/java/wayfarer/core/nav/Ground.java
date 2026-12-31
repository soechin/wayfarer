package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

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
		/** They fall so deep there that it hurts, onto a floor that does not. Only on ground {@link #withDrops}, otherwise this is danger. */
		DROP,
		/** They must not get into it: something that hurts, or a drop that is too deep or whose floor is not known. */
		DANGER
	}

	/**
	 * @param feet  where their feet are in the column, or null when they do not get there
	 * @param floor how high their feet are then; without end for a wall, and without end below them for danger and what they avoid
	 * @param gap   which part of the column is free for them: not the leaf of a door, which is like a wall of its own
	 */
	record Column(Side side, Pos feet, double floor, Gap gap) {
		boolean isDoorway() {
			return !gap.equals(Gap.WHOLE);
		}

		/** Whether a body whose middle is there, seen from the corner of the column, and that reaches into the column, runs into the leaf of a door. */
		private boolean hasLeafAt(double x, double z) {
			return gap.minX() > 0 && x - Body.HALF_WIDTH < gap.minX() - EPSILON || gap.maxX() < 1 && x + Body.HALF_WIDTH > gap.maxX() + EPSILON
				|| gap.minZ() > 0 && z - Body.HALF_WIDTH < gap.minZ() - EPSILON || gap.maxZ() < 1 && z + Body.HALF_WIDTH > gap.maxZ() + EPSILON;
		}
	}

	/**
	 * A place where a body that is thrown can come down, and be hurt by that.
	 *
	 * @param likely which part of the body is over it, from 0 to 1
	 * @param damage the health that the fall costs, without end where something hurts or no floor is known
	 */
	public record Landing(double likely, double damage) {
	}

	private record Way(Pos from, int x, int z) {
	}

	/** Small enough that a body that stands exactly at a wall does not touch it because of rounding. */
	private static final double EPSILON = 1e-6;
	/**
	 * Design choice: closer together than the body is wide, so that no block is missed in between. Cost: the corner of one can be, by up to
	 * 0.18 blocks (derived: at 45 degrees, half of the 0.35 blocks along x and z between two samples). A fight looks again every tick.
	 */
	private static final double SAMPLE = 0.5;
	/**
	 * How far down a floor is looked for. Derived: a fall from there costs all of the 20 health that a player has as a rule (vanilla, {@code
	 * Attributes.MAX_HEALTH}).
	 */
	private static final int DEEPEST = 20 + Body.MAX_DROP;

	private static final Column WALL = new Column(Side.WALL, null, Double.POSITIVE_INFINITY, Gap.WHOLE);
	private static final Column AVOIDED = new Column(Side.AVOIDED, null, Double.NEGATIVE_INFINITY, Gap.WHOLE);
	private static final Column DANGER = new Column(Side.DANGER, null, Double.NEGATIVE_INFINITY, Gap.WHOLE);

	private final Grid grid;
	private final boolean andBack;
	/** How many blocks down they may go. */
	private final int most;
	private final Map<Way, Column> known = new HashMap<>();
	private final Map<Way, Double> bottoms = new HashMap<>();

	public Ground(Grid grid) {
		this(grid, false, grid.mostDrop());
	}

	private Ground(Grid grid, boolean andBack, int most) {
		this.grid = grid;
		this.andBack = andBack;
		this.most = most;
	}

	/** The same for whoever has to get back to where they are: a step down that a jump does not get them up again is danger. */
	public static Ground andBack(Grid grid) {
		return new Ground(grid, true, grid.mostDrop());
	}

	/** The same for whoever would rather be hurt by a fall than by something worse, see {@link Stride}. */
	public static Ground withDrops(Grid grid) {
		return new Ground(grid, false, Math.max(DEEPEST, grid.mostDrop()));
	}

	/** The place below feet that are in the air, or null when it is too far down. */
	Pos below(Pos feet) {
		for (int down = 0; down <= most; down++) {
			if (grid.place(feet.down(down)) != null) return feet.down(down);
		}
		return null;
	}

	Column column(Pos feet, int x, int z) {
		return known.computeIfAbsent(new Way(feet, x, z), way -> find(way.from(), x, z));
	}

	private Column find(Pos feet, int x, int z) {
		Place from = grid.place(feet);
		if (feet.x() == x && feet.z() == z) return new Column(Side.FREE, feet, from.floor(), Gap.of(grid, from.room(from.floor())));
		int y = feet.y();
		for (Pos pos = new Pos(x, Moves.highest(from), z); pos.y() >= y - most - 1; pos = pos.down(1)) {
			Cell in = grid.cell(pos);
			Place to = Place.of(pos, in, grid.cell(pos.down(1)));
			if (to != null) {
				double step = Moves.step(from, to, most);
				if (!Double.isNaN(step) && grid.open(Moves.room(from, to))) {
					// Whoever is hurt already gets out of there, too.
					if (grid.hurts(pos) && !grid.hurts(feet) || andBack && !Moves.canClimb(to, from)) return DANGER;
					Gap gap = Gap.of(grid, to.room(Math.max(from.floor(), to.floor())));
					Side side = step > Body.STEP_HEIGHT ? Side.CLIMB : Fall.hurts(from.floor() - to.floor(), grid.mostDrop()) ? Side.DROP : Side.FREE;
					return new Column(side, pos, to.floor(), gap);
				}
			}
			if (pos.y() <= y + 1 && !in.hasRoom()) return pos.y() < y - grid.mostDrop() - 1 ? DANGER : in.top() > 0 ? WALL : isHarmful(in) ? DANGER : AVOIDED;
		}
		return DANGER;
	}

	/** Whether it hurts, as far as that is known. */
	private static boolean isHarmful(Cell cell) {
		return cell.kind() == Cell.Kind.HARMFUL || cell.kind() == Cell.Kind.UNLOADED;
	}

	/**
	 * Whether a body gets straight from there to the middle of {@code to} without touching a wall, danger or what they avoid. Not through a doorway:
	 * at an angle it would run into the frame or the leaf, so the player goes through from step to step.
	 */
	boolean isClear(Pos feet, double x, double z, Pos to) {
		double toX = to.x() + 0.5;
		double toZ = to.z() + 0.5;
		int samples = (int) Math.ceil(Math.hypot(toX - x, toZ - z) / SAMPLE);
		Pos at = feet;
		for (int i = 1; i <= samples; i++) {
			double midX = x + (toX - x) * i / samples;
			double midZ = z + (toZ - z) * i / samples;
			if (under(at, midX, midZ).stream().anyMatch(column -> column.feet() == null || column.side() == Side.DROP || column.isDoorway())) return false;
			at = column(at, (int) Math.floor(midX), (int) Math.floor(midZ)).feet();
		}
		return at.y() == to.y();
	}

	/**
	 * Whether a body gets straight from there to the middle of {@code to} without any step up or down: everything that it passes over is
	 * equally high, see {@link Body#isLevel}, including what it is over now, and no doorway. Unlike in {@link #isClear}, no corner is missed.
	 *
	 * @param room how much of that there has to be on each side of the body
	 */
	boolean isLevel(Pos feet, double x, double z, Pos to, double room) {
		return isLevel(feet, x, z, to, room, _ -> true);
	}

	/** The same, and nothing is beside the way that a route keeps away from. */
	boolean isOpen(Pos feet, double x, double z, Pos to, double room) {
		return isLevel(feet, x, z, to, room, pos -> Danger.factor(grid, pos) == 1);
	}

	private boolean isLevel(Pos feet, double x, double z, Pos to, double room, Predicate<Pos> isGood) {
		if (!to.equals(column(feet, to.x(), to.z()).feet())) return false;
		double lowest = Double.POSITIVE_INFINITY;
		double highest = Double.NEGATIVE_INFINITY;
		for (Pos pos : passed(x, z, to, room)) {
			Column column = column(feet, pos.x(), pos.z());
			if (column.feet() == null || column.isDoorway() || !isGood.test(column.feet())) return false;
			lowest = Math.min(lowest, column.floor());
			highest = Math.max(highest, column.floor());
		}
		return Body.isLevel(highest - lowest);
	}

	/** The blocks, as high as {@code to}, in whose columns a body gets on the straight way to the middle of {@code to}, with that much room on each side. */
	private static List<Pos> passed(double x, double z, Pos to, double room) {
		double wayX = to.x() + 0.5 - x;
		double wayZ = to.z() + 0.5 - z;
		// Not 0, for a body that is right there.
		double length = Math.max(Math.hypot(wayX, wayZ), EPSILON);
		double roomX = room * Math.abs(wayZ) / length;
		double roomZ = room * Math.abs(wayX) / length;
		// Derived: seen along the way, a square is as wide as its side times (|x| + |z|) / length of the way, and the body and a block touch
		// when their middles are less than half of both widths apart. Here all of it is multiplied by the length.
		double touching = (Body.HALF_WIDTH + 0.5 - EPSILON) * (Math.abs(wayX) + Math.abs(wayZ)) + room * length;
		List<Pos> passed = new ArrayList<>();
		for (int cx = first(Math.min(x, x + wayX) - roomX); cx <= last(Math.max(x, x + wayX) + roomX); cx++) {
			for (int cz = first(Math.min(z, z + wayZ) - roomZ); cz <= last(Math.max(z, z + wayZ) + roomZ); cz++) {
				double apart = Math.abs((cx + 0.5 - x) * wayZ - (cz + 0.5 - z) * wayX);
				if (apart <= touching) passed.add(new Pos(cx, to.y(), cz));
			}
		}
		return passed;
	}

	/** Whether a part of the body whose middle is there, and that comes from {@code feet}, is over a column like that. */
	boolean touches(Pos feet, double x, double z, Side side) {
		for (Column column : under(feet, x, z)) if (column.side() == side) return true;
		return false;
	}

	/** Whether that body runs into something there when its feet are at height {@code y}. */
	boolean isBlocked(Pos feet, double x, double z, double y) {
		for (Column column : under(feet, x, z)) if (column.floor() > y + EPSILON) return true;
		return false;
	}

	/** How high the floor is on which that body lands from height {@code y}. */
	double floor(Pos feet, double x, double z, double y) {
		double highest = Double.NEGATIVE_INFINITY;
		for (Column column : under(feet, x, z)) if (column.floor() <= y + EPSILON) highest = Math.max(highest, column.floor());
		return highest;
	}

	/**
	 * The columns that this body is over, and a wall for each one in which it runs into the leaf of a door. A fight asks for them some thousand times in a
	 * tick. Measured: with streams, that took more than half of the time in which it decides what to do, so there are none here.
	 */
	private List<Column> under(Pos feet, double x, double z) {
		List<Column> under = new ArrayList<>();
		for (int cx = first(x); cx <= last(x); cx++) {
			for (int cz = first(z); cz <= last(z); cz++) {
				Column column = column(feet, cx, cz);
				under.add(column);
				if (column.hasLeafAt(x - cx, z - cz)) under.add(WALL);
			}
		}
		return under;
	}

	/**
	 * Which part of that body is over danger or something else that they do not go into, from 0 to 1.
	 *
	 * @param drops whether a drop counts as well
	 */
	double danger(Pos feet, double x, double z, boolean drops) {
		double area = 0;
		for (int cx = first(x); cx <= last(x); cx++) {
			for (int cz = first(z); cz <= last(z); cz++) {
				Side side = column(feet, cx, cz).side();
				if (side == Side.AVOIDED || side == Side.DANGER || drops && side == Side.DROP) area += overlap(x, cx) * overlap(z, cz);
			}
		}
		return area;
	}

	/**
	 * Where a body that is thrown from there can come down and be hurt, for each block of the way where it can. It flies over what is lower. A wall stops it, and so do
	 * water and a fence. What is lower than the place below its middle counts as well, for the part of the body that is over it.
	 *
	 * @param feet   where the feet are, also in the air
	 * @param toX    how far it is thrown along x for each block
	 * @param toZ    the same along z
	 * @param blocks how far it is thrown
	 * @param up     how high it is thrown
	 */
	public List<List<Landing>> whenThrown(Pos feet, double x, double z, double toX, double toZ, int blocks, double up) {
		List<List<Landing>> way = new ArrayList<>();
		Pos at = below(feet);
		if (at == null) return way;
		double top = Math.max(feet.y(), column(at, at.x(), at.z()).floor()) + up;
		for (int far = 1; far <= blocks; far++) {
			double byX = x + far * toX;
			double byZ = z + far * toZ;
			Column under = column(at, (int) Math.floor(byX), (int) Math.floor(byZ));
			List<Landing> landings = landings(at, byX, byZ, top, damage(at, under, (int) Math.floor(byX), (int) Math.floor(byZ), top));
			if (!landings.isEmpty()) way.add(landings);
			if (under.side() == Side.WALL || under.side() == Side.AVOIDED) break;
			if (under.side() == Side.CLIMB) at = under.feet();
		}
		return way;
	}

	/** @param least what it costs where the middle of the body is */
	private List<Landing> landings(Pos feet, double x, double z, double top, double least) {
		List<Landing> landings = List.of();
		for (int cx = first(x); cx <= last(x); cx++) {
			for (int cz = first(z); cz <= last(z); cz++) {
				double damage = Math.max(least, damage(feet, column(feet, cx, cz), cx, cz, top));
				if (damage == 0) continue;
				if (landings.isEmpty()) landings = new ArrayList<>();
				landings.add(new Landing(overlap(x, cx) * overlap(z, cz), damage));
			}
		}
		return landings;
	}

	/** What it costs to fall into that column from the height {@code top}. */
	private double damage(Pos feet, Column column, int x, int z, double top) {
		double floor = switch (column.side()) {
			case FREE, CLIMB, WALL, DROP -> column.floor();
			case AVOIDED -> Double.POSITIVE_INFINITY;
			case DANGER -> bottoms.computeIfAbsent(new Way(feet, x, z), way -> bottom(way.from(), x, z));
		};
		return Fall.damage(top - floor, grid.mostDrop());
	}

	/** How high the floor is in a column of danger; without end below them where something hurts or there is none, and without end above where nobody is hurt. */
	private double bottom(Pos feet, int x, int z) {
		for (int y = feet.y() + 1; y >= feet.y() - DEEPEST; y--) {
			Pos pos = new Pos(x, y, z);
			Cell cell = grid.cell(pos);
			if (isHarmful(cell) || grid.hurts(pos)) return Double.NEGATIVE_INFINITY;
			if (cell.top() > 0) return y + cell.top();
			if (cell.kind() == Cell.Kind.AVOID) return y + 1;
			// Vanilla: water and a cobweb end a fall without harm (Entity.resetFallDistance).
			if (!cell.hasRoom()) return Double.POSITIVE_INFINITY;
		}
		return Double.NEGATIVE_INFINITY;
	}

	/** Where the feet of a body are that goes on to there from the block beside it, also in the air, or null when it does not get there. */
	public Pos onward(Pos feet, double x, double z) {
		Pos from = below(feet);
		boolean gets = from != null && column(from, (int) Math.floor(x), (int) Math.floor(z)).feet() != null;
		return gets ? onward(from, x, z, column(from, from.x(), from.z()).floor()) : null;
	}

	/**
	 * The same from the place where they are, and there when it does not get there.
	 *
	 * @param y how high they are. Above a drop, the edge of what is higher still holds the body up, until all of it is over the drop.
	 */
	Pos onward(Pos feet, double x, double z, double y) {
		Column to = column(feet, (int) Math.floor(x), (int) Math.floor(z));
		return to.feet() == null || to.side() == Side.DROP && floor(feet, x, z, y) > to.floor() + EPSILON ? feet : to.feet();
	}

	/** The health that it costs to fall that many blocks onto a floor. */
	double damage(double blocks) {
		return Fall.damage(blocks, grid.mostDrop());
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
