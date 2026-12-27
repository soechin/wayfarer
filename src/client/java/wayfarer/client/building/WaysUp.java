package wayfarer.client.building;

import wayfarer.core.building.Vicinity;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.observe.Box;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Where on the building the player gets to over a pillar beside it, such as on top of a wall or onto the roof, where they walk on without it. Client
 * thread only.
 */
final class WaysUp {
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
	}

	/** How long it takes to get to each place that can be reached at all, the soonest first. */
	private final Map<Pos, Double> ticks = new LinkedHashMap<>();
	/** The way to each of those to which there is none without such a pillar. */
	private final Map<Pos, WayUp> ways = new HashMap<>();
	private final Map<Pos, WayBack> backs = new HashMap<>();
	private final Look look;

	/**
	 * @param box     what the building takes up
	 * @param near    what is near something to do
	 * @param stands  tells where no pillar is of use
	 */
	WaysUp(Look look, Box box, Vicinity near, Helpers helpers, Stands stands) {
		this.look = look;
		int size = helpers.hold(look.place) ? helpers.pillar().size() : 0;
		Pos foot = helpers.foot(look.place);
		double each = helpers.each(foot);
		Map<Pos, Double> all = new HashMap<>();
		look.region().ticks().forEach((place, way) -> all.put(place, way + size * each));
		int most = stands.isUpInVain() ? 0 : Math.min(helpers.wayUp(), size == 0 ? helpers.spare() : helpers.spare() + size);
		int lowest = lowest(all.keySet());
		List<WayUp> up = new ArrayList<>();
		for (int x = box.x1() - 1; x <= box.x2() + 1; x++) {
			for (int z = box.z1() - 1; z <= box.z2() + 1; z++) {
				for (int y = box.y1(); y <= box.y2() + 1; y++) {
					Pos to = new Pos(x, y, z);
					if (all.containsKey(to) || !near.has(to) || !look.grid.standable(to)) continue;
					for (Pos beside : to.beside()) {
						for (int higher = 1; higher <= Math.min(most, y - 1 - lowest); higher++) {
							Pos from = beside.down(higher + 1);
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
			}
		}
		// Whoever stands on a pillar goes on with that one.
		up.sort(Comparator.<WayUp, Boolean>comparing(way -> size == 0 || !way.foot().equals(foot)).thenComparing(WayUp::inWay).thenComparingDouble(WayUp::ticks));
		for (WayUp way : up) {
			if (ways.containsKey(way.to())) continue;
			Region.around(look.grid, way.to(), Look.AROUND).ticks().forEach((place, on) -> {
				if (all.containsKey(place)) return;
				all.put(place, way.ticks() + on);
				ways.put(place, way);
			});
		}
		all.entrySet().stream().sorted(Map.Entry.comparingByValue()).forEach(place -> ticks.put(place.getKey(), place.getValue()));
	}

	/**
	 * The places on a building to which a player gets over such a pillar.
	 *
	 * @param grid    the world with the building in it
	 * @param reached where they get to without a pillar
	 */
	static Set<Pos> onTop(Grid grid, Region reached, Box box, int highest) {
		Set<Pos> all = new LinkedHashSet<>();
		int lowest = lowest(reached.ticks().keySet());
		for (int x = box.x1() - 1; x <= box.x2() + 1; x++) {
			for (int z = box.z1() - 1; z <= box.z2() + 1; z++) {
				for (int y = box.y1(); y <= box.y2() + 1; y++) {
					Pos to = new Pos(x, y, z);
					if (reached.has(to) || all.contains(to) || !grid.standable(to)) continue;
					if (to.beside().stream().anyMatch(beside -> IntStream.rangeClosed(1, Math.min(highest, to.y() - 1 - lowest)).anyMatch(higher -> reached.has(beside.down(higher + 1))
						&& IntStream.rangeClosed(0, higher + 2).allMatch(up -> grid.cell(beside.down(higher + 1).up(up)).kind() == Cell.Kind.OPEN)))) {
						Region.around(grid, to, Look.AROUND).ticks().keySet().stream().filter(place -> !reached.has(place)).forEach(all::add);
					}
				}
			}
		}
		return all;
	}

	private static int lowest(Set<Pos> places) {
		return places.stream().mapToInt(Pos::y).min().orElse(0);
	}

	/** How long it takes to get to each place, the soonest first. */
	Map<Pos, Double> ticks() {
		return ticks;
	}

	/** The way up to that place, or null for one to which they get without any. */
	WayUp to(Pos place) {
		return ways.get(place);
	}

	/** Whether a player who has got up to that place like that would not get back to the pillar any more when that block is there. */
	boolean cuts(Pos place, Pos block) {
		WayUp way = to(place);
		return way != null && backs.computeIfAbsent(way.to(), to -> look.wayBack(to, ways::containsKey)).isCut(place, block);
	}
}
