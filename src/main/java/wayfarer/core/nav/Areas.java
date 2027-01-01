package wayfarer.core.nav;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The places to stand in a world that changes block by block, parted into areas: from each place in one of them the player gets to all others in it with steps
 * that lead back as well. So where they get to from somewhere is known without a search. When a block comes or goes, only what is around it is looked at again,
 * and where it parts an area, only the smaller side of it, or as far as the way around it is. So this takes no longer in a large building than in a small one.
 */
public final class Areas {
	/** One of them. */
	public static final class Area {
		private final Set<Pos> places = new LinkedHashSet<>();

		private Area() {
		}

		/** They change with {@link Areas#change}. */
		public Set<Pos> places() {
			return Collections.unmodifiableSet(places);
		}
	}

	/** Who is told that a place has come to an area, or gone from one. */
	@FunctionalInterface
	public interface Watcher {
		/**
		 * @param from where it has been, or null when it is new
		 * @param to   where it is now, or null when nobody can stand there any more
		 */
		void moved(Pos place, Area from, Area to);
	}

	/** Some places of an area that hang together. */
	private static final class Side {
		private final Set<Pos> places;
		/** Those of them from which it is still to be looked where they lead. */
		private final Deque<Pos> open;

		private Side(Pos first) {
			places = new HashSet<>(Set.of(first));
			open = new ArrayDeque<>(places);
		}

		private void add(Pos place) {
			places.add(place);
			open.add(place);
		}

		private void add(Side other) {
			places.addAll(other.places);
			open.addAll(other.open);
		}
	}

	/**
	 * Derived: how far above the block with the feet one can be that changes where a step leads. The feet are less than a block higher than that one begins, a
	 * jump takes them up 1.25 ({@link Body#JUMP_HEIGHT}), and the head is 1.8 above them: 4.05. As no floor is that high, the head ends in the third.
	 */
	private static final int ABOVE = 3;
	/** Derived: how far below it. Nobody gets back up more than 1.25, so that they step down onto the second one at most. */
	private static final int BELOW = 2;

	private final Map<Pos, Area> areas = new HashMap<>();
	/** Where one step leads from each place in them. */
	private final Map<Pos, Steps> steps = new HashMap<>();
	private final Cubes cubes = new Cubes();
	private final Watcher watcher;
	private Grid grid;

	/** @param grid the world, which goes {@link Grid#andBack}. What is in it is known only as far as somebody asks for it with {@link #find}. In water there is no area */
	public Areas(Grid grid, Watcher watcher) {
		this.grid = grid;
		this.watcher = watcher;
	}

	/** The places around these blocks between which there can be other steps once they have come or gone. All other steps stay as they are. */
	public static Set<Pos> near(Collection<Pos> blocks) {
		return blocks.stream().flatMap(block -> IntStream.rangeClosed(-ABOVE, BELOW).mapToObj(block::up)).flatMap(place -> Stream.concat(Stream.of(place), place.beside().stream()))
			.collect(Collectors.toCollection(LinkedHashSet::new));
	}

	/** That in which a place is, or null when nobody can stand there, or nobody has asked for it. */
	public Area at(Pos place) {
		return areas.get(place);
	}

	/** The places in all of them between these two corners. */
	public List<Pos> between(Pos low, Pos high) {
		return cubes.between(low, high);
	}

	/** Takes in the area around a place, unless it is known already or nobody can stand there. */
	public void find(Pos start) {
		if (areas.containsKey(start) || !grid.standable(start)) return;
		Area area = new Area();
		move(start, area);
		Deque<Pos> open = new ArrayDeque<>(List.of(start));
		while (!open.isEmpty()) {
			forEachStep(open.remove(), place -> !areas.containsKey(place), place -> {
				move(place, area);
				open.add(place);
			});
		}
	}

	/**
	 * Goes by how the world is after some blocks have come or gone. What is around them is known from then on.
	 *
	 * @param grid   that world, which goes {@link Grid#andBack}
	 * @param blocks where they have come or gone
	 */
	public void change(Grid grid, Collection<Pos> blocks) {
		Set<Pos> near = near(blocks);
		List<Set<Pos>> together = together(near);
		this.grid = grid;
		near.stream().filter(place -> areas.containsKey(place) && !grid.standable(place)).forEach(place -> move(place, null));
		// Every step that has changed was one between two of these. So when those that are left of them still hang together, all of it does.
		part(together);
		near.forEach(this::find);
		near.stream().filter(areas::containsKey).forEach(place -> {
			steps.put(place, grid.steps(place));
			join(place);
		});
	}

	/**
	 * Those of these places that hung together before something changed, without a way around over any others. Two to which one got from each other only farther around,
	 * such as both sides of a wall with a door somewhere, still hang together that way: nobody has to go there and see.
	 */
	private List<Set<Pos>> together(Set<Pos> near) {
		List<Set<Pos>> all = new ArrayList<>();
		Set<Pos> known = new HashSet<>();
		for (Pos first : near) {
			if (!areas.containsKey(first) || !known.add(first)) continue;
			Set<Pos> some = new LinkedHashSet<>();
			Deque<Pos> open = new ArrayDeque<>(List.of(first));
			while (!open.isEmpty()) {
				Pos from = open.remove();
				some.add(from);
				steps.get(from).moves().stream().map(Moves.Move::to).filter(to -> near.contains(to) && areas.containsKey(to) && steps.get(to).leadTo(from) && known.add(to))
					.forEach(open::add);
			}
			all.add(some);
		}
		return all;
	}

	private void move(Pos place, Area to) {
		Area from = to == null ? areas.remove(place) : areas.put(place, to);
		if (from == null) {
			cubes.add(place);
			steps.put(place, grid.steps(place));
		} else {
			from.places.remove(place);
		}
		if (to == null) {
			cubes.remove(place);
			steps.remove(place);
		} else {
			to.places.add(place);
		}
		watcher.moved(place, from, to);
	}

	/** Makes one area of all those to which a step leads from there. */
	private void join(Pos place) {
		forEachStep(place, to -> areas.get(to) != areas.get(place), to -> {
			Area one = areas.get(place);
			Area other = areas.get(to);
			boolean isSmaller = one.places.size() < other.places.size();
			List.copyOf((isSmaller ? one : other).places).forEach(moved -> move(moved, isSmaller ? other : one));
		});
	}

	/** Makes an area of its own of each side of what hangs together no more, but for the largest one. Each of these sets did, as far as its places are still there. */
	private void part(List<Set<Pos>> together) {
		Deque<Set<Pos>> open = new ArrayDeque<>(together);
		List<Set<Pos>> done = new ArrayList<>();
		while (!open.isEmpty()) {
			Set<Pos> some = open.remove();
			done.add(some);
			List<Area> parted = new ArrayList<>();
			some.stream().filter(areas::containsKey).collect(Collectors.groupingBy(areas::get, LinkedHashMap::new, Collectors.toList()))
				.forEach((area, places) -> parted.addAll(part(area, places)));
			// What was linked only through such a side can hang together no more either.
			for (Area own : parted) {
				List<Set<Pos>> linked = Stream.concat(open.stream(), done.stream()).filter(places -> places.stream().anyMatch(own.places::contains)).toList();
				if (linked.size() == 1) continue;
				open.removeAll(linked);
				done.removeAll(linked);
				open.add(linked.stream().flatMap(Set::stream).collect(Collectors.toCollection(LinkedHashSet::new)));
			}
		}
	}

	/** The same for these places of an area; answers those that it has made. */
	private List<Area> part(Area area, List<Pos> places) {
		List<Area> parted = new ArrayList<>();
		List<Side> sides = new ArrayList<>(places.stream().map(Side::new).toList());
		// Each of them goes on by one place in turn, so that it is over as soon as all but one are at their end.
		for (int i = 0; sides.size() > 1; i = (i + 1) % sides.size()) {
			Side side = sides.get(i);
			if (side.open.isEmpty()) {
				sides.remove(side);
				Area own = new Area();
				side.places.forEach(place -> move(place, own));
				parted.add(own);
				continue;
			}
			// They can go on over places that are new, such as the top of what has come.
			forEachStep(side.open.remove(), place -> areas.getOrDefault(place, area) == area && !side.places.contains(place), place -> {
				side.add(place);
				sides.stream().filter(other -> other != side && other.places.contains(place)).findFirst().ifPresent(other -> {
					sides.remove(other);
					side.add(other);
				});
			});
		}
		return parted;
	}

	/** Goes through the places to which a step leads from there that leads back as well. */
	private void forEachStep(Pos from, Predicate<Pos> which, Consumer<Pos> then) {
		for (Moves.Move move : grid.steps(from).moves()) if (which.test(move.to()) && leads(from, move.to()) && leadsBack(move.to(), from)) then.accept(move.to());
	}

	private boolean leadsBack(Pos from, Pos to) {
		return grid.steps(from).leadTo(to) && leads(from, to);
	}

	private boolean leads(Pos from, Pos to) {
		return grid.delay(null, from, to) < Double.POSITIVE_INFINITY;
	}
}
