package wayfarer.client.building;

import wayfarer.core.building.Vicinity;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Where on the building the player gets to over a pillar beside it, such as on top of a wall or onto the roof, where they walk on without it. Client
 * thread only.
 */
final class WaysUp {
	/** Derived: what a player takes on top of a pillar, the feet, the head, and the place above it into which they jump for the last block. */
	private static final int ROOM = 3;
	/**
	 * One of these ways.
	 *
	 * @param foot   where the pillar stands
	 * @param higher how many blocks it has
	 * @param to     where the player steps to from there
	 * @param ticks  how long it takes to get there
	 * @param inWay  whether the pillar stands where a part of the building goes, such as the overhang of a roof, which can only come when it is gone
	 */
	record WayUp(Pos foot, int higher, Pos to, double ticks, boolean inWay) {
		/** Whether the pillar is there, or the player on top of it, also while they jump. */
		private boolean takes(Pos at) {
			return at.x() == foot.x() && at.z() == foot.z() && at.y() >= foot.y() && at.y() <= foot.y() + higher + 2;
		}
	}

	/** How long it takes to get to each place that can be reached at all, the soonest first. */
	private final Map<Pos, Double> ticks = new LinkedHashMap<>();
	/** The ways to each of those to which there is none without such a pillar, the soonest first. The others lead to another place of the same part of the building. */
	private final Map<Pos, List<WayUp>> ways = new HashMap<>();
	private final Map<Pos, Region> around = new HashMap<>();
	private final Map<Pos, WayBack> backs = new HashMap<>();
	private final Look look;

	/**
	 * @param near    what is near something to do
	 * @param stands  tells where no pillar is of use
	 * @param farther whether to look all around the building, and for what else one gets onto it from, such as the roof on which a tower goes; that takes longer
	 */
	WaysUp(Look look, Vicinity near, Helpers helpers, Stands stands, boolean farther) {
		this.look = look;
		int size = helpers.hold(look.place) ? helpers.pillar().size() : 0;
		Pos foot = helpers.foot(look.place);
		double each = helpers.each(foot);
		Map<Pos, Double> all = new HashMap<>();
		(farther ? look.farAround() : look.region()).ticks().forEach((place, way) -> all.put(place, way + size * each));
		int most = stands.isUpInVain() ? 0 : Math.min(helpers.wayUp(), size == 0 ? helpers.spare() : helpers.spare() + size);
		int lowest = lowest(all.keySet());
		// On top of the pillar that they have left, the player is on the way down. They need no second one to get there.
		Predicate<Pos> isUp = to -> !all.containsKey(to) && !look.isTop(to) && look.grid.standable(to) && !look.grid.isDoorway(to);
		Set<Pos> tops = look.floors().stream().filter(to -> near.has(to) && isUp.test(to)).collect(Collectors.toCollection(LinkedHashSet::new));
		if (farther) {
			for (Pos to : List.copyOf(tops)) {
				if (around.values().stream().noneMatch(part -> part.has(to))) around(to).ticks().keySet().stream().filter(isUp).forEach(tops::add);
			}
		}
		List<WayUp> up = new ArrayList<>();
		for (Pos to : tops) {
			for (Pos beside : to.beside()) {
				Pos top = top(look.grid, to, beside);
				for (int higher = 1; higher <= Math.min(most, top.y() - lowest); higher++) {
					Pos from = top.down(higher);
					Double way = all.get(from);
					if (way == null) continue;
					boolean here = size > 0 && from.equals(foot);
					List<Pos> filled = IntStream.rangeClosed(0, higher + 2).mapToObj(from::up).filter(look::isFilled).toList();
					if (!filled.stream().allMatch(stands::comesLater)) break;
					if (here && higher < size || stands.isNoPillar(from) || stands.isNoWay(from.up(higher), to) || look.grid.cell(from.up(higher + 2)).kind() != Cell.Kind.OPEN) break;
					if (here ? higher == size || helpers.fit(look.grid, look.place, higher - size) : helpers.fit(look.ground, from, higher)) {
						up.add(new WayUp(from, higher, to, here ? (higher - size) * each : way + higher * each, !filled.isEmpty()));
					}
					break;
				}
			}
		}
		// Whoever stands on a pillar goes on with that one.
		up.sort(Comparator.<WayUp, Boolean>comparing(way -> size == 0 || !way.foot().equals(foot)).thenComparing(WayUp::inWay).thenComparingDouble(WayUp::ticks));
		for (WayUp way : up) {
			if (ways.containsKey(way.to())) {
				if (size == 0) ways.get(way.to()).add(way);
				continue;
			}
			List<WayUp> there = new ArrayList<>(List.of(way));
			around(way.to()).ticks().forEach((place, on) -> {
				if (all.containsKey(place) || look.isTop(place)) return;
				all.put(place, way.ticks() + on);
				ways.put(place, there);
			});
		}
		all.entrySet().stream().sorted(Map.Entry.comparingByValue()).forEach(place -> ticks.put(place.getKey(), place.getValue()));
	}

	/**
	 * A part of a building to which a player gets over such a pillar.
	 *
	 * @param places where they walk around there
	 * @param ways   what each of the pillars takes that lead there, with the room of the player on top of it, or only one of them when nobody asks for all
	 */
	record Top(Set<Pos> places, List<Set<Pos>> ways) {
		/** Of how many blocks the lowest of these pillars is. */
		int higher() {
			return ways.stream().mapToInt(Set::size).min().orElseThrow() - ROOM;
		}

		/** Whether no such pillar can be there any more when there is something in these places. */
		boolean isCut(Set<Pos> taken) {
			return ways.stream().noneMatch(way -> Collections.disjoint(way, taken));
		}
	}

	/**
	 * The parts of a building to which a player gets over such a pillar.
	 *
	 * @param grid    the world with the building in it
	 * @param floors  the places at the building where there can be something to stand on
	 * @param reached where they get to without a pillar
	 * @param highest how many blocks a pillar has at most
	 * @param all     whether to look for all of the pillars
	 */
	static List<Top> tops(Grid grid, Collection<Pos> floors, Set<Pos> reached, int highest, boolean all) {
		List<Top> tops = new ArrayList<>();
		int lowest = lowest(reached);
		for (Pos to : floors) {
			if (reached.contains(to)) continue;
			Top known = tops.stream().filter(top -> top.places().contains(to)).findFirst().orElse(null);
			if (known != null && !all || !grid.standable(to) || grid.isDoorway(to)) continue;
			List<Set<Pos>> ways = to.beside().stream().map(beside -> top(grid, to, beside)).flatMap(top -> ways(grid, top, reached, Math.min(highest, top.y() - lowest))).toList();
			if (ways.isEmpty()) continue;
			if (known == null) {
				known = new Top(Region.around(grid, to, Look.AROUND).ticks().keySet().stream().filter(place -> !reached.contains(place)).collect(Collectors.toSet()), new ArrayList<>());
				tops.add(known);
			}
			known.ways().addAll(ways);
		}
		return tops;
	}

	/** What the pillars take that lead up there from one of those places. No such pillar goes through a block, so what is below the first one does not matter. */
	private static Stream<Set<Pos>> ways(Grid grid, Pos top, Set<Pos> reached, int highest) {
		Predicate<Pos> isFree = at -> grid.cell(at).kind() == Cell.Kind.OPEN;
		if (!IntStream.range(0, ROOM).mapToObj(top::up).allMatch(isFree)) return Stream.empty();
		return IntStream.rangeClosed(1, highest).mapToObj(top::down).takeWhile(isFree).filter(reached::contains)
			.map(foot -> IntStream.range(foot.y(), top.y() + ROOM).mapToObj(y -> new Pos(foot.x(), y, foot.z())).collect(Collectors.toSet()));
	}

	/** The top of the pillar in the column of {@code beside} from which the player gets to {@code to}: one below it, but not where a jump does not get as high, such as onto a slab. */
	private static Pos top(Grid grid, Pos to, Pos beside) {
		return grid.floor(to) - beside.down(1).y() > Body.JUMP_HEIGHT ? beside : beside.down(1);
	}

	private static int lowest(Set<Pos> places) {
		return places.stream().mapToInt(Pos::y).min().orElse(0);
	}

	/** The places in them. */
	static Set<Pos> onTop(Grid grid, Collection<Pos> floors, Set<Pos> reached, int highest) {
		return tops(grid, floors, reached, highest, false).stream().flatMap(top -> top.places().stream()).collect(Collectors.toSet());
	}

	/** How long it takes to get to each place, the soonest first. */
	Map<Pos, Double> ticks() {
		return ticks;
	}

	private Region around(Pos to) {
		return around.computeIfAbsent(to, place -> Region.around(look.grid, place, Look.AROUND));
	}

	/** Whether there is any such way. */
	boolean isAny() {
		return !ways.isEmpty();
	}

	/** The soonest way up to that place, or null for one to which they get without any. */
	WayUp to(Pos place) {
		List<WayUp> all = ways.get(place);
		return all == null ? null : all.getFirst();
	}

	/**
	 * The soonest one over which a player also gets down again who has placed a block from there, or null when there is none. Whoever puts up a pillar does so
	 * where it is not in the way of what they go up for.
	 */
	WayUp to(Pos place, Pos block) {
		if (!ways.containsKey(place)) return null;
		Set<Pos> taken = look.taken(block);
		return ways.get(place).stream().filter(way -> taken.stream().noneMatch(at -> way.takes(at) || way.to().equals(at)) && around(way.to()).has(place)).findFirst()
			.filter(way -> !backs.computeIfAbsent(way.to(), to -> look.wayBack(to, ways::containsKey)).isCut(place, block)).orElse(null);
	}

	/** Whether there is none of these, although there is a way up. */
	boolean cuts(Pos place, Pos block) {
		return ways.containsKey(place) && to(place, block) == null;
	}
}
