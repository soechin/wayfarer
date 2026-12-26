package wayfarer.core.building;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.observe.Box;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Which ways a building leaves open to the player, so that nobody walls themselves in while there is something else to do. */
public final class WaysOut {
	/**
	 * Design choice: how many places to look at for a way around a new block. Enough for the way out of a door and once around a house of 20 by 20. Cost:
	 * a block that can only be walked around on a longer way counts as one that parts the places beside it, and is placed later than others.
	 */
	static final int AROUND = 2_000;

	/** Ends when all of these places were reached. */
	private record Each(Set<Pos> missing) implements PathFinder.Target {
		@Override
		public boolean reachedAt(Pos p) {
			missing.remove(p);
			return missing.isEmpty();
		}

		/** Where they are says nothing about the way there. */
		@Override
		public double distance(Pos p) {
			return missing.size();
		}

		@Override
		public double estimate(Pos p) {
			return 0;
		}
	}

	private WaysOut() {
	}

	/** The world after something has come to these places. Which ways can be walked in it, {@link Grid#andBack} has to say anew. */
	public static Grid with(Grid grid, Map<Pos, Cell> cells) {
		return (x, y, z) -> {
			Cell cell = cells.get(new Pos(x, y, z));
			return cell == null ? grid.cell(x, y, z) : cell;
		};
	}

	/**
	 * Whether a block would part places beside it between which one can walk now.
	 *
	 * @param grid    the world as it is
	 * @param cells   what the block means for walking, in each place that it takes
	 * @param reached where the player gets to now
	 */
	public static boolean parts(Grid grid, Map<Pos, Cell> cells, Predicate<Pos> reached) {
		Grid after = with(grid, cells).andBack();
		Set<Pos> near = new HashSet<>();
		for (Pos block : cells.keySet()) {
			// It is in the way of whoever has the feet or the head there, or jumps from two blocks below, and each of them gets one block up or down.
			for (int y = -2; y <= 1; y++) {
				Pos at = block.up(y);
				near.add(at);
				near.addAll(at.beside());
			}
		}
		near.removeIf(place -> !reached.test(place) || !after.standable(place));
		return near.size() > 1 && !PathFinder.search(after, near.iterator().next(), new Each(near), AROUND).found();
	}

	/**
	 * Whether a player is closed in who gets only to the places in {@code now}. That is so when they get no farther than the building, and also when they
	 * are in the smaller part of what they could walk around in before, such as in a tunnel after its mouth was closed. One who gets to none, because they
	 * swim or are in the air, is not.
	 *
	 * @param widest how many places they could get to before, counted as far as those in {@code now} were
	 * @param box    what the building takes up
	 */
	public static boolean isClosedIn(Region now, int widest, Box box) {
		return now.whole() && !now.ticks().isEmpty() && (now.ticks().size() * 2 < widest || now.ticks().keySet().stream().allMatch(place -> isAt(box, place)));
	}

	/** Whether the place is on, above or below the ground that the building takes up. */
	public static boolean isAt(Box box, Pos place) {
		return place.x() >= box.x1() && place.x() <= box.x2() && place.z() >= box.z1() && place.z() <= box.z2();
	}
}
