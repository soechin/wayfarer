package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Where a player can click so that blocks come to the places that need one: on the sides of the blocks beside these places. It goes by how far away
 * a side is and which way it faces, and not by what is in between. That takes much less time than to look, so it is there to choose where to look.
 */
public final class Clicks {
	private static final int[][] BESIDE = {{0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, 1, 0}};

	/** Where the eyes of the player are. */
	public record Eye(double x, double y, double z) {
		/** Whether the place is right below the eyes or where they are, so that the player is in it or stands on it. */
		private boolean isAbove(Pos place) {
			return place.x() == (int) Math.floor(x) && place.z() == (int) Math.floor(z) && place.y() <= y;
		}

		private double aside(Pos place) {
			return Math.hypot(place.x() + 0.5 - x, place.z() + 0.5 - z);
		}
	}

	/** The middle of a side, and the way it faces, which is toward the place. */
	private record Side(double x, double y, double z, int wayX, int wayY, int wayZ) {
		static Side of(Pos place, int[] to) {
			return new Side(place.x() + 0.5 + to[0] / 2.0, place.y() + 0.5 + to[1] / 2.0, place.z() + 0.5 + to[2] / 2.0, -to[0], -to[1], -to[2]);
		}

		/** Something in the place itself that has to go first. It can be hit from everywhere. */
		static Side inside(Pos place) {
			return new Side(place.x() + 0.5, place.y() + 0.5, place.z() + 0.5, 0, 0, 0);
		}

		boolean isInReach(Eye eye, double range) {
			double toX = eye.x() - x;
			double toY = eye.y() - y;
			double toZ = eye.z() - z;
			boolean facesAway = toX * wayX + toY * wayY + toZ * wayZ <= 0 && (wayX != 0 || wayY != 0 || wayZ != 0);
			return !facesAway && toX * toX + toY * toY + toZ * toZ < range * range;
		}
	}

	/**
	 * What there is to click on for one place.
	 *
	 * @param now   the sides that are there already
	 * @param later those of blocks that are still to be placed as well
	 */
	private record Sides(List<Side> now, List<Side> later) {
	}

	private final Map<Pos, Sides> sides = new LinkedHashMap<>();

	/**
	 * @param places those that need a block
	 * @param dig    those of them from which something has to be dug first
	 * @param solid  whether there is a block to click on
	 */
	public Clicks(Collection<Pos> places, Set<Pos> dig, Predicate<Pos> solid) {
		Set<Pos> all = Set.copyOf(places);
		for (Pos place : places) {
			Sides beside = new Sides(new ArrayList<>(), new ArrayList<>());
			if (dig.contains(place)) {
				beside.now().add(Side.inside(place));
			} else {
				for (int[] to : BESIDE) {
					Pos other = place.offset(to[0], to[1], to[2]);
					if (solid.test(other)) beside.now().add(Side.of(place, to));
					else if (all.contains(other)) beside.later().add(Side.of(place, to));
				}
			}
			sides.put(place, beside);
		}
	}

	/** Whether there is something to click on for that place, wherever the player stands. */
	public boolean touches(Pos place) {
		return !sides.get(place).now().isEmpty();
	}

	/**
	 * The places to which a block can come now with the eyes there: the lowest first, and of those the farthest, because what is near hides what is
	 * behind it.
	 */
	public List<Pos> from(Eye eye, double range) {
		return sides.entrySet().stream().filter(place -> isNow(place, eye, range)).map(Map.Entry::getKey)
			.sorted(Comparator.comparingInt(Pos::y).thenComparing(Comparator.comparingDouble(eye::aside).reversed())).toList();
	}

	private static boolean isNow(Map.Entry<Pos, Sides> place, Eye eye, double range) {
		return !eye.isAbove(place.getKey()) && place.getValue().now().stream().anyMatch(side -> side.isInReach(eye, range));
	}

	/** To how many places a block can come from there, one after the other; none when it cannot begin with one. */
	public int count(Eye eye, double range) {
		int now = 0;
		int later = 0;
		for (Map.Entry<Pos, Sides> place : sides.entrySet()) {
			if (isNow(place, eye, range)) now++;
			else if (!eye.isAbove(place.getKey()) && place.getValue().later().stream().anyMatch(side -> side.isInReach(eye, range))) later++;
		}
		return now == 0 ? 0 : now + later;
	}
}
