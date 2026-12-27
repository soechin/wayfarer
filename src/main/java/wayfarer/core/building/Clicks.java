package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Where a player can click so that blocks come to the places that need one: on the sides of the blocks beside these places. It goes by how far away
 * a side is, which way it faces and how the block would stand, and not by what is in between. That takes much less time than to look, so it is there to
 * choose where to look.
 */
public final class Clicks {
	private static final int[][] BESIDE = {{0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, 1, 0}};
	/** Which part of a side is above the middle of its upper half, or below that of its lower one. Where on a half it is does not matter to a block. */
	private static final double HALF = 0.25;
	/**
	 * Design choice: how far from the middle of a block to look for a point to click on, as a part of its size, to each side.
	 * Cost: a block of which only a thinner strip shows at an edge counts as hidden.
	 */
	public static final double ASIDE = 0.375;
	/** The points on a side that are tried, along each of its two axes. A player who stands beside a place turns a block by a look past the middle. */
	private static final double[][] POINTS = {{0, 0}, {-ASIDE, 0}, {ASIDE, 0}, {0, -ASIDE}, {0, ASIDE},
		{-ASIDE, -ASIDE}, {ASIDE, -ASIDE}, {-ASIDE, ASIDE}, {ASIDE, ASIDE}};

	/**
	 * Where the eyes of the player are.
	 *
	 * @param y   NaN in a place without a floor, such as one where a helper block is: nobody stands there, so nothing is in reach
	 * @param off how far off that they can be along x and along z, for a player who still has to walk there
	 * @param low how far down the player takes up what is below the eyes: only the body does when they lean out over an edge
	 */
	public record Eye(double x, double y, double z, double off, double low) {
		/** Those of a player who stands right below them, so that all that is there holds them up. */
		public Eye(double x, double y, double z, double off) {
			this(x, y, z, off, Double.NEGATIVE_INFINITY);
		}

		/** Whether the place is right below the eyes or where they are, so that the player is in it or stands on it. */
		public boolean isAbove(Pos place) {
			return place.x() == (int) Math.floor(x) && place.z() == (int) Math.floor(z) && place.y() <= y && place.y() + 1 > low;
		}

		private double aside(Pos place) {
			return Math.hypot(place.x() + 0.5 - x, place.z() + 0.5 - z);
		}
	}

	/**
	 * A side of a block to click on.
	 *
	 * @param block where that block is
	 * @param way   one step in the way that the side faces
	 */
	public record Side(Pos block, Pos way) {
	}

	/** How clicks turn the block for one place, when it can stand in more than one way or not everywhere. */
	public interface Turn {
		/** Whether a click on that side can bring it there as it is to stand, at least from somewhere. */
		boolean canCome(Side side);

		/**
		 * Whether this one does, by a player who looks so far along each axis.
		 *
		 * @param upper whether it is on the upper half of a side that faces to the north, east, south or west
		 */
		boolean comes(Side side, boolean upper, double x, double y, double z);
	}

	/** The middle of a side, or something in the place itself that has to go first. That can be hit from everywhere, so it has no {@code side}. */
	private record Spot(double x, double y, double z, Side side) {
		static Spot of(Side side) {
			Pos block = side.block(), way = side.way();
			return new Spot(block.x() + 0.5 + way.x() / 2.0, block.y() + 0.5 + way.y() / 2.0, block.z() + 0.5 + way.z() / 2.0, side);
		}

		static Spot in(Pos place, Side side) {
			return new Spot(place.x() + 0.5, place.y() + 0.5, place.z() + 0.5, side);
		}

		/** Whether a click on it does what it is to do. The hand is taken to get anywhere on the side when it gets to the middle of it. */
		boolean isInReach(Eye eye, double range, Turn turn) {
			double toX = x - eye.x();
			double toY = y - eye.y();
			double toZ = z - eye.z();
			if (!(toX * toX + toY * toY + toZ * toZ < range * range)) return false;
			if (side == null) return true;
			Pos way = side.way();
			if (toX * way.x() + toY * way.y() + toZ * way.z() >= 0) return false;
			if (turn == null) return true;
			for (double[] point : POINTS) {
				boolean comes = way.y() != 0 ? comes(turn, false, toX + point[0], toY, toZ + point[1], eye.off())
					: comes(turn, point[1] > 0, toX + (way.x() == 0 ? point[0] : 0), toY + (point[1] > 0 ? HALF : -HALF), toZ + (way.z() == 0 ? point[0] : 0), eye.off());
				if (comes) return true;
			}
			return false;
		}

		/** Whether it does so wherever they get to stand there: right between two ways that a block can face, one step to a side would turn it. */
		private boolean comes(Turn turn, boolean upper, double toX, double toY, double toZ, double off) {
			if (off == 0) return turn.comes(side, upper, toX, toY, toZ);
			for (int x = -1; x <= 1; x += 2) {
				for (int z = -1; z <= 1; z += 2) if (!turn.comes(side, upper, toX + x * off, toY, toZ + z * off)) return false;
			}
			return true;
		}
	}

	/**
	 * What there is to click on for one place.
	 *
	 * @param now   what is there already
	 * @param later the sides of blocks that are still to be placed as well
	 * @param turn  or null when it is all the same how the block is placed
	 */
	private record Spots(List<Spot> now, List<Spot> later, Turn turn) {
		boolean isNow(Pos place, Eye eye, double range) {
			return !eye.isAbove(place) && isInReach(now, eye, range);
		}

		boolean isEver(Pos place, Eye eye, double range) {
			return !eye.isAbove(place) && (isInReach(now, eye, range) || isInReach(later, eye, range));
		}

		/** It is asked so often that a stream would take much of the time. */
		private boolean isInReach(List<Spot> spots, Eye eye, double range) {
			for (Spot spot : spots) if (spot.isInReach(eye, range, turn)) return true;
			return false;
		}
	}

	/**
	 * How long and how wide the columns are in which the places are kept, in blocks as a power of two, so that not all of them have to be looked at from each
	 * place where the player could stand. Any size does. Estimated: with 8 blocks the hand gets into one to four of them.
	 */
	private static final int COLUMN = 3;

	/** A column of places. */
	private record Column(int x, int z) {
	}

	private final Map<Pos, Spots> spots = new LinkedHashMap<>();
	private final Map<Column, Map<Pos, Spots>> columns = new HashMap<>();

	/**
	 * @param places those that need a block
	 * @param dig    those of them from which something has to be dug first
	 * @param solid  whether there is a block to click on
	 * @param turns  tells for each place how its block is turned, or null when that does not matter
	 */
	public Clicks(Collection<Pos> places, Set<Pos> dig, Predicate<Pos> solid, Function<Pos, Turn> turns) {
		Set<Pos> all = Set.copyOf(places);
		for (Pos place : places) {
			List<Spot> now = new ArrayList<>();
			List<Spot> later = new ArrayList<>();
			Turn turn = dig.contains(place) ? null : turns.apply(place);
			if (dig.contains(place)) {
				now.add(Spot.in(place, null));
			} else {
				for (int[] to : BESIDE) {
					Spot spot = Spot.of(new Side(place.offset(to[0], to[1], to[2]), new Pos(-to[0], -to[1], -to[2])));
					Pos beside = spot.side().block();
					List<Spot> which = solid.test(beside) ? now : all.contains(beside) ? later : null;
					if (which != null && (turn == null || turn.canCome(spot.side()))) which.add(spot);
				}
				// A half of the block is there already, such as one of two slabs, and is clicked on itself.
				if (solid.test(place)) for (int up : new int[] {1, -1}) now.add(Spot.in(place, new Side(place, new Pos(0, up, 0))));
			}
			Spots beside = new Spots(now, later, turn);
			spots.put(place, beside);
			columns.computeIfAbsent(new Column(place.x() >> COLUMN, place.z() >> COLUMN), _ -> new LinkedHashMap<>()).put(place, beside);
		}
	}

	/** Those of which a side can be in reach, and some more. A place begins up to one block before that side. */
	private Stream<Map.Entry<Pos, Spots>> near(Eye eye, double range) {
		List<Map<Pos, Spots>> near = new ArrayList<>();
		for (int x = column(eye.x() - range - 1); x <= column(eye.x() + range); x++) {
			for (int z = column(eye.z() - range - 1); z <= column(eye.z() + range); z++) {
				Map<Pos, Spots> column = columns.get(new Column(x, z));
				if (column != null) near.add(column);
			}
		}
		return near.stream().flatMap(column -> column.entrySet().stream());
	}

	private static int column(double at) {
		return (int) Math.floor(at) >> COLUMN;
	}

	/**
	 * Whether a click on that side is in reach with the eyes there, and does what it is to do.
	 *
	 * @param turn or null when it is all the same how the block is placed
	 */
	public static boolean isInReach(Side side, Eye eye, double range, Turn turn) {
		return Spot.of(side).isInReach(eye, range, turn);
	}

	/**
	 * Whether no click for that place is in reach, whatever is beside it. That is told at once, and holds for most of the places around a large building.
	 *
	 * @param x      where the eyes are along each axis when the player stands on no helper blocks
	 * @param higher on how many of them they can stand at the most
	 */
	public static boolean isTooFar(Pos place, double x, double y, double z, int higher, double range) {
		double toX = Math.max(0, Math.max(place.x() - x, x - place.x() - 1));
		double toY = Math.max(0, Math.max(place.y() - y - higher, y - place.y() - 1));
		double toZ = Math.max(0, Math.max(place.z() - z, z - place.z() - 1));
		return toX * toX + toY * toY + toZ * toZ >= range * range;
	}

	/** Whether there is something to click on for that place, wherever the player stands. */
	public boolean touches(Pos place) {
		return !spots.get(place).now().isEmpty();
	}

	/**
	 * The places to which a block can come now with the eyes there: the lowest first, and of those the farthest, because what is near hides what is
	 * behind it.
	 */
	public List<Pos> from(Eye eye, double range) {
		return near(eye, range).filter(place -> place.getValue().isNow(place.getKey(), eye, range)).map(Map.Entry::getKey)
			.sorted(Comparator.comparingInt(Pos::y).thenComparing(Comparator.comparingDouble(eye::aside).reversed())).toList();
	}

	/** The sides on which a click brings a block to that place with the eyes there, as it is to stand; none when something has to be dug there first. */
	public List<Side> sides(Pos place, Eye eye, double range) {
		Spots beside = spots.get(place);
		return beside.now().stream().filter(spot -> spot.side() != null && spot.isInReach(eye, range, beside.turn())).map(Spot::side).toList();
	}

	/** To how many places a block can come from there, one after the other; none when it cannot begin with one. */
	public int count(Eye eye, double range) {
		// From most places nothing at all is in reach, which is found out sooner than how much it is.
		if (near(eye, range).noneMatch(place -> place.getValue().isNow(place.getKey(), eye, range))) return 0;
		return (int) near(eye, range).filter(place -> place.getValue().isEver(place.getKey(), eye, range)).count();
	}
}
