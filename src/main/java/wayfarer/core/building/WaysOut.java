package wayfarer.core.building;

import wayfarer.core.nav.Areas;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.nav.Ways;
import wayfarer.core.observe.Box;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Which ways a building leaves open to the player, so that nobody walls themselves in while there is something else to do. */
public final class WaysOut {
	private WaysOut() {
	}

	/**
	 * Whether a block would part places beside it: one can walk from one to the other now, and no more by then. The same when it is {@link Cell#OPEN}, for one
	 * that is dug.
	 *
	 * @param grid    the world as it is
	 * @param cells   what the block means for walking, in each place that it takes
	 * @param reached where the player gets to now
	 */
	public static boolean parts(Grid grid, Map<Pos, Cell> cells, Predicate<Pos> reached) {
		Grid now = grid.andBack();
		Grid after = grid.with(cells).andBack();
		Set<Pos> near = Areas.near(cells.keySet());
		Set<Pos> left = near.stream().filter(after::standable).collect(Collectors.toSet());
		List<Pos> places = left.stream().filter(reached).toList();
		if (places.size() < 2) return false;
		Predicate<Pos> isGone = place -> !left.contains(place);
		// Whoever still gets to where a step led, or several over what is gone, gets everywhere. So what is far away is looked at only when that is lost.
		List<Ways> known = new ArrayList<>();
		for (Pos from : left) {
			Ways ways = from(after, from, known);
			for (Pos to : Ways.next(now, from, near, isGone)) {
				boolean leadsBack = Ways.next(now, to, near, isGone).contains(from);
				if (leadsBack ? ways.isCutFrom(to, from) : !ways.leadTo(to)) return reached.test(from) && reached.test(to) || areParted(now, after, places);
			}
		}
		return false;
	}

	/** The {@code known} ways that lead back from there, or else new ones, which are known from then on. As most lead back, one search does for nearly all places. */
	private static Ways from(Grid grid, Pos from, List<Ways> known) {
		return known.stream().filter(some -> some.leadBackFrom(from)).findFirst().orElseGet(() -> {
			Ways ways = new Ways(grid, from);
			known.add(ways);
			return ways;
		});
	}

	/** The same for these places alone, however far around the way from one to another led. */
	private static boolean areParted(Grid now, Grid after, List<Pos> places) {
		List<Ways> known = new ArrayList<>();
		return places.stream().anyMatch(from -> {
			Ways before = new Ways(now, from);
			Ways then = from(after, from, known);
			return places.stream().anyMatch(to -> !then.leadTo(to) && before.leadTo(to));
		});
	}

	/**
	 * The places right at a block that the player gets to now, and no more once that has changed.
	 *
	 * @param after   the world by then
	 * @param reached where the player gets to now
	 * @param then    where they get to by then
	 */
	public static List<Pos> cutOff(Grid after, Pos block, Predicate<Pos> reached, Region then) {
		return Areas.near(List.of(block)).stream().filter(place -> reached.test(place) && !then.has(place) && after.standable(place)).toList();
	}

	/**
	 * Whether a player at {@code from} gets no more to where some of the rest of the work is under their feet once a block is gone, although they do now.
	 *
	 * @param after  the world by then. Where it ends tells which way round still counts, see {@link Stretch#around(Grid, Pos)}
	 * @param isRest whether a player with the feet there has some of it under them
	 */
	public static boolean cutsOff(Grid now, Grid after, Pos from, Pos block, Predicate<Pos> isRest) {
		Ways before = new Ways(now, from);
		Ways then = new Ways(after, from);
		return Areas.near(List.of(block)).stream().filter(after::standable).filter(place -> before.leadTo(place) && !then.leadTo(place))
			.anyMatch(place -> Region.around(after, place, Integer.MAX_VALUE).ticks().keySet().stream().anyMatch(isRest));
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
		return isClosedIn(now, widest, place -> isAt(box, place));
	}

	/**
	 * The same for work that takes up something else than a box.
	 *
	 * @param within whether a place is no way out, because it belongs to the work
	 */
	public static boolean isClosedIn(Region now, int widest, Predicate<Pos> within) {
		return now.whole() && !now.ticks().isEmpty() && (now.ticks().size() * 2 < widest || now.ticks().keySet().stream().allMatch(within));
	}

	/** Whether the place is on, above or below the ground that the building takes up. */
	public static boolean isAt(Box box, Pos place) {
		return place.x() >= box.x1() && place.x() <= box.x2() && place.z() >= box.z1() && place.z() <= box.z2();
	}
}
