package wayfarer.core.building;

import wayfarer.core.nav.Areas;
import wayfarer.core.nav.Areas.Area;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Cubes;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Where the player gets to at a building from some places and back, in a world in which blocks come and go: all of the areas in which they begin and get away from
 * the building, and those up on it to which they get from there over a pillar. Where they get away from none, it is the areas in which they begin.
 * <p>
 * What a place has to do with that follows from the blocks around it and in its column. So when a block comes or goes, only the places there are looked at again,
 * and the areas are counted anew from what these were before and are now. This takes no longer at a large building than at a small one, other than where a whole
 * area is reached from then on, or no more.
 */
public final class Reach implements Places {
	/** Derived: what a player takes on top of a pillar, the feet, the head, and the place above it into which they jump for the last block. */
	public static final int ROOM = 3;

	/**
	 * What a building is for a player at it.
	 *
	 * @param box   what it takes up
	 * @param wayUp how many blocks a pillar has at most
	 * @param air   the height from which on there is only air, for an x and a z
	 */
	public record Work(Box box, int wayUp, IntBinaryOperator air) {
		/** Whether nothing of the building is around the player there, or above them, so that they get away, be it over helper blocks. */
		private boolean isOutside(Grid world, Pos place) {
			return !WaysOut.isAt(box, place) || isFree(world, place, Math.min(box.y2() + 1, air.applyAsInt(place.x(), place.z())));
		}

		/** Whether nothing at all is above the player there, be it of the building or not. */
		private boolean isUnderSky(Grid world, Pos place) {
			return isFree(world, place, air.applyAsInt(place.x(), place.z()));
		}

		/** Whether nothing is above the player there up to that height. */
		private static boolean isFree(Grid world, Pos place, int top) {
			return IntStream.range(place.y() + 2, top).allMatch(y -> world.cell(place.x(), y, place.z()).kind() == Cell.Kind.OPEN);
		}
	}

	/**
	 * What a place has to do with it.
	 *
	 * @param begins    whether the player begins there, or is there when something has come to where they began
	 * @param isOutside see {@link Work#isOutside}
	 * @param feet      where a pillar can stand over which they get there
	 */
	private record Fact(boolean begins, boolean isOutside, List<Pos> feet) {
	}

	/** What is so of the places in an area. */
	private static final class Tally {
		private int begins;
		private int outside;
		/** To which areas the places belong where a pillar can stand over which one gets up here, each with how many there are. */
		private final Map<Area, Integer> feet = new LinkedHashMap<>();
		/** To which areas one gets over a pillar from here. */
		private final Map<Area, Integer> tops = new LinkedHashMap<>();
		private boolean isOpen;
		private boolean isReached;
	}

	private final Work work;
	private final Areas areas;
	private final Map<Pos, Fact> facts = new HashMap<>();
	/** Where one gets over a pillar that stands in a place. */
	private final Map<Pos, Set<Pos>> tops = new HashMap<>();
	private final Map<Area, Tally> tallies = new LinkedHashMap<>();
	/** The areas of which something has changed since it was last told which of them are reached. */
	private final Set<Area> touched = new LinkedHashSet<>();
	/** The places that have come to another area since then, or are new or gone. */
	private final Set<Pos> moved = new LinkedHashSet<>();
	/** In how many areas the player begins and gets away. */
	private int open;
	/** When each place was reached that was not before. */
	private final Map<Pos, Integer> reached = new HashMap<>();
	/** See {@link #closed}; null as long as nobody has asked for them. */
	private ComeAndGone closed;
	/** The places that can have come to these since somebody has asked for them last, or gone from there. */
	private final Set<Pos> unsure = new LinkedHashSet<>();
	private int time;
	private int lowest = Integer.MAX_VALUE;
	private Grid world;
	private Predicate<Pos> begins;

	/**
	 * @param world   which goes {@link Grid#andBack}
	 * @param floors  where there can be something to stand on at the building, and right beside it
	 * @param begins  whether the player begins in a place
	 * @param from    all of these places
	 */
	public Reach(Work work, Grid world, Collection<Pos> floors, Predicate<Pos> begins, Collection<Pos> from) {
		this.work = work;
		this.world = world;
		this.begins = begins;
		areas = new Areas(world, this::moved);
		floors.forEach(areas::find);
		from.forEach(place -> areas.find(land(place)));
		grow(settle());
	}

	/**
	 * Goes by how things are now; answers the places to which the player gets from now on, or no more, and some others.
	 *
	 * @param world  which goes {@link Grid#andBack}
	 * @param blocks where something has come or gone in it
	 * @param begins whether the player begins in a place
	 * @param others for which places that can be another answer than before
	 */
	public Set<Pos> change(Grid world, Collection<Pos> blocks, Predicate<Pos> begins, Collection<Pos> others) {
		this.begins = begins;
		Set<Pos> changed = new HashSet<>(look(world, blocks, others));
		// The floor in a place can be another one than before, such as on a slab.
		changed.addAll(blocks);
		grow(changed);
		return changed;
	}

	private Set<Pos> look(Grid world, Collection<Pos> blocks, Collection<Pos> others) {
		this.world = world;
		// Whoever began in what is filled is on top of it, be it far above the block. What is near it is looked at anyway.
		Set<Pos> begun = Stream.concat(blocks.stream().map(block -> block.up(1)), others.stream()).map(this::land).collect(Collectors.toCollection(LinkedHashSet::new));
		Set<Pos> places = new LinkedHashSet<>(Areas.near(blocks));
		places.addAll(begun);
		blocks.forEach(block -> around(block, places));
		places.forEach(this::forget);
		areas.change(world, blocks);
		begun.forEach(areas::find);
		places.stream().filter(place -> areas.at(place) != null).forEach(this::note);
		if (closed != null) unsure.addAll(places);
		return settle();
	}

	/** Takes note of when the player has got to those of these places to which they get now. */
	private void grow(Set<Pos> changed) {
		List<Pos> grown = changed.stream().filter(this::has).toList();
		if (!grown.isEmpty()) time++;
		grown.forEach(place -> reached.put(place, time));
	}

	/**
	 * The same when some blocks are there as well, until something changes.
	 *
	 * @param world that world
	 */
	public Places with(Grid world, Collection<Pos> blocks) {
		Grid now = this.world;
		Map<Pos, Boolean> then = new HashMap<>();
		look(world, blocks, Set.of()).forEach(place -> then.put(place, has(place)));
		look(now, blocks, Set.of());
		return new Changed(this, then);
	}

	/** Where else than near a block something of {@link Fact} depends on it. Only places that are known count: there is nothing to stand on in all the others. */
	private void around(Pos block, Set<Pos> places) {
		// Below it, as far as nothing else is over the place.
		for (Pos place = block.down(2); place.y() >= lowest; place = place.down(1)) {
			places.add(place);
			if (!isFree(place.up(1))) break;
		}
		// Beside the top of each pillar that it is under, or in the way of.
		List<Pos> beside = block.beside().stream().flatMap(side -> areas.between(side.down(ROOM - 1), side.up(work.wayUp() + 2)).stream()).toList();
		int highest = beside.stream().mapToInt(Pos::y).max().orElse(block.y()) - 1;
		Pos top = block;
		while (top.y() < highest && isFree(top.up(1))) top = top.up(1);
		int last = top.y() + 1;
		beside.stream().filter(place -> place.y() <= last).forEach(places::add);
	}

	private boolean isFree(Pos place) {
		return world.cell(place).kind() == Cell.Kind.OPEN;
	}

	/** Whether something has come to a place where somebody was, who is on top of it then. Nothing of the building is outside its box. */
	private boolean isFilled(Pos place) {
		return WaysOut.isAt(work.box(), place) && place.y() >= work.box().y1() && place.y() <= work.box().y2() && !world.open(List.of(place)) && !world.standable(place);
	}

	/** Where a player is who was in that place before something came to it. */
	private Pos land(Pos place) {
		while (isFilled(place)) place = place.up(1);
		return place;
	}

	private boolean begins(Pos place) {
		return Stream.concat(Stream.of(place), Stream.iterate(place.down(1), this::isFilled, below -> below.down(1))).anyMatch(begins);
	}

	/** Where a pillar can stand over which the player gets to that place. No such pillar goes through a block, so there is at most one to each side. */
	private List<Pos> feet(Pos to) {
		Box box = work.box();
		if (to.x() < box.x1() - 1 || to.x() > box.x2() + 1 || to.z() < box.z1() - 1 || to.z() > box.z2() + 1 || to.y() < box.y1() || to.y() > box.y2() + 1) return List.of();
		return world.isDoorway(to) ? List.of() : to.beside().stream().map(beside -> foot(top(world, to, beside))).filter(Objects::nonNull).toList();
	}

	/** The top of the pillar in the column of {@code beside} from which the player gets to {@code to}: one below it, but not where a jump does not get as high, such as onto a slab. */
	public static Pos top(Grid world, Pos to, Pos beside) {
		return world.floor(to) - beside.down(1).y() > Body.JUMP_HEIGHT ? beside : beside.down(1);
	}

	private Pos foot(Pos top) {
		if (!IntStream.range(0, ROOM).mapToObj(top::up).allMatch(this::isFree)) return null;
		return IntStream.rangeClosed(1, work.wayUp()).mapToObj(top::down).takeWhile(this::isFree).filter(world::standable).findFirst().orElse(null);
	}

	private void moved(Pos place, Area from, Area to) {
		if (from != null) {
			count(place, from, -1);
			countAsFoot(place, from, -1);
		}
		if (to != null) {
			if (from == null) note(place);
			else count(place, to, 1);
			countAsFoot(place, to, 1);
		}
		moved.add(place);
	}

	/** Takes note of what a place has to do with it, unless that is known. */
	private void note(Pos place) {
		if (facts.containsKey(place)) return;
		lowest = Math.min(lowest, place.y());
		Fact fact = new Fact(begins(place), work.isOutside(world, place), feet(place));
		facts.put(place, fact);
		fact.feet().forEach(foot -> tops.computeIfAbsent(foot, _ -> new LinkedHashSet<>()).add(place));
		count(place, areas.at(place), 1);
	}

	private void forget(Pos place) {
		if (!facts.containsKey(place)) return;
		count(place, areas.at(place), -1);
		facts.remove(place).feet().forEach(foot -> tops.get(foot).remove(place));
	}

	private Tally tally(Area area) {
		touched.add(area);
		return tallies.computeIfAbsent(area, _ -> new Tally());
	}

	/** Counts what a place has to do with it, as far as that is known, for the area in which it is. */
	private void count(Pos place, Area in, int by) {
		Fact fact = facts.get(place);
		if (fact == null) return;
		Tally tally = tally(in);
		if (fact.begins()) tally.begins += by;
		if (fact.isOutside()) tally.outside += by;
		fact.feet().stream().map(areas::at).filter(Objects::nonNull).forEach(foot -> link(foot, in, by));
	}

	/** The same for the pillars that can stand in that place. */
	private void countAsFoot(Pos place, Area in, int by) {
		tops.getOrDefault(place, Set.of()).forEach(top -> link(in, areas.at(top), by));
	}

	private void link(Area foot, Area top, int by) {
		tally(top).feet.merge(foot, by, Reach::sum);
		tally(foot).tops.merge(top, by, Reach::sum);
	}

	/** Null for none, which takes it out of a map. */
	private static Integer sum(int one, int other) {
		return one + other == 0 ? null : one + other;
	}

	/** Tells anew which areas are reached; answers the places with which that can have changed. */
	private Set<Pos> settle() {
		boolean gotAway = open > 0;
		Set<Area> all = new LinkedHashSet<>(touched);
		for (Area area : touched) {
			Tally tally = tallies.get(area);
			boolean isOpen = tally.begins > 0 && tally.outside > 0;
			if (isOpen == tally.isOpen) continue;
			tally.isOpen = isOpen;
			open += isOpen ? 1 : -1;
			all.addAll(tally.tops.keySet());
		}
		touched.clear();
		if (gotAway != open > 0) all.addAll(tallies.keySet());
		for (Area area : all) {
			Tally tally = tallies.get(area);
			boolean isReached = open == 0 ? tally.begins > 0 : tally.isOpen || tally.feet.keySet().stream().anyMatch(foot -> tallies.get(foot).isOpen);
			if (isReached != tally.isReached) moved.addAll(area.places());
			tally.isReached = isReached;
			if (area.places().isEmpty()) tallies.remove(area);
		}
		// In the order in which they have moved. That of Set.copyOf is another one each time the game runs, and so would be the way in which something is built.
		Set<Pos> changed = new LinkedHashSet<>(moved);
		moved.clear();
		if (closed != null) unsure.addAll(changed);
		return changed;
	}

	/**
	 * The places in rooms into which the player does not get. One under the open sky is in none. These are the same places each time, which change with the world as
	 * soon as somebody asks for them again. Whether a place is one of them follows from the blocks at it, from the first one above it and from whether its area is
	 * reached. So only where that has changed it is looked at again.
	 *
	 * @param blocks where there is something in this world that is still to come. Where the player gets to now and no more by then, one of these is in the way, so that
	 *               what it cuts off begins right around it, such as a cave under the building
	 */
	public Places closed(Collection<Pos> blocks) {
		if (closed == null) {
			Areas.near(blocks).forEach(areas::find);
			settle();
			closed = new ComeAndGone();
			tallies.keySet().forEach(area -> unsure.addAll(area.places()));
		}
		if (!unsure.isEmpty()) closed.look(unsure, place -> areas.at(place) != null && !has(place) && !work.isUnderSky(world, place));
		unsure.clear();
		return closed;
	}

	@Override
	public boolean has(Pos place) {
		Area area = areas.at(place);
		return area != null && tallies.get(area).isReached;
	}

	@Override
	public Stream<Pos> stream() {
		return tallies.entrySet().stream().filter(area -> area.getValue().isReached).flatMap(area -> area.getKey().places().stream());
	}

	@Override
	public List<Pos> between(Pos low, Pos high) {
		return areas.between(low, high).stream().filter(this::has).toList();
	}

	@Override
	public int time() {
		return time;
	}

	@Override
	public boolean hasGrown(Pos low, Pos high, int since) {
		return since < time && between(low, high).stream().anyMatch(place -> reached.get(place) > since);
	}

	/** The same for a player who begins in other places, until something changes. */
	public Places from(Stream<Pos> places) {
		Set<Area> from = new LinkedHashSet<>();
		// Where there is an area, nothing is filled.
		places.map(place -> areas.at(place) == null ? land(place) : place).forEach(place -> {
			areas.find(place);
			if (areas.at(place) != null) from.add(areas.at(place));
		});
		settle();
		Set<Area> away = from.stream().filter(area -> tallies.get(area).outside > 0).collect(Collectors.toCollection(LinkedHashSet::new));
		List.copyOf(away).forEach(area -> away.addAll(tallies.get(area).tops.keySet()));
		return new Some(areas, away.isEmpty() ? from : away);
	}

	/**
	 * Other places than some, but for a few of them.
	 *
	 * @param then whether each place belongs to them that does not do so as before
	 */
	private record Changed(Places places, Map<Pos, Boolean> then) implements Places {
		@Override
		public boolean has(Pos place) {
			return then.getOrDefault(place, places.has(place));
		}

		@Override
		public Stream<Pos> stream() {
			return Stream.concat(places.stream().filter(place -> !then.containsKey(place)), then.keySet().stream().filter(then::get));
		}

		@Override
		public List<Pos> between(Pos low, Pos high) {
			return Stream.concat(places.between(low, high).stream().filter(place -> !then.containsKey(place)), then.keySet().stream().filter(place -> then.get(place) && Cubes.isIn(place, low, high))).toList();
		}
	}

	/** Those in some of the areas. */
	private record Some(Areas areas, Set<Area> reached) implements Places {
		@Override
		public boolean has(Pos place) {
			return reached.contains(areas.at(place));
		}

		@Override
		public Stream<Pos> stream() {
			return reached.stream().flatMap(area -> area.places().stream());
		}

		@Override
		public List<Pos> between(Pos low, Pos high) {
			return areas.between(low, high).stream().filter(this::has).toList();
		}
	}
}
