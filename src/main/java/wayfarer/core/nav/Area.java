package wayfarer.core.nav;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Some places, from each of which a player gets to every other. When a block comes or goes, only what is around it is looked at again, so that this takes no
 * longer in a large building than in a small one.
 */
public final class Area {
	/**
	 * Derived: how far above the block with the feet one can be that changes where a step leads. The feet are less than a block higher than that one begins, a
	 * jump takes them up 1.25 ({@link Body#JUMP_HEIGHT}), and the head is 1.8 above them: 4.05. As no floor is that high, the head ends in the third.
	 */
	private static final int ABOVE = 3;
	/** Derived: how far below it. Nobody gets back up more than 1.25, so that they step down onto the second one at most. */
	private static final int BELOW = 2;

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

	private final Set<Pos> places;

	private Area(Set<Pos> places) {
		this.places = places;
	}

	/** That around a place, however large it is; an empty one when nobody can stand there. The world is one that goes {@link Grid#andBack}. */
	public static Area around(Grid grid, Pos start) {
		return new Area(new LinkedHashSet<>(Region.around(grid, start, Integer.MAX_VALUE).ticks().keySet()));
	}

	/** They change with {@link #change}. */
	public Set<Pos> places() {
		return Collections.unmodifiableSet(places);
	}

	/** The places around these blocks between which there can be other steps once they have come or gone. All other steps stay as they are. */
	public static Set<Pos> near(Collection<Pos> blocks) {
		return blocks.stream().flatMap(block -> IntStream.rangeClosed(-ABOVE, BELOW).mapToObj(block::up)).flatMap(place -> Stream.concat(Stream.of(place), place.beside().stream()))
			.collect(Collectors.toCollection(LinkedHashSet::new));
	}

	/** Whether a player gets from one of these places to all others. */
	private static boolean isOne(Grid grid, Set<Pos> places) {
		return places.size() < 2 || PathFinder.search(grid, places.iterator().next(), new Each(new HashSet<>(places)), PathFinder.MAX_VISITED).found();
	}

	/**
	 * Goes by how the world is after some blocks have come or gone; answers whether it is still one area, which has lost or gained some places there. Otherwise,
	 * or when that cannot be told from there, it is to be looked for anew, and this one is of no use any more.
	 *
	 * @param grid   that world, which goes {@link Grid#andBack}
	 * @param blocks where they have come or gone
	 */
	public boolean change(Grid grid, Collection<Pos> blocks) {
		Set<Pos> near = near(blocks);
		// Only through water there are ways over what is no place to stand.
		if (near.stream().anyMatch(grid::swims)) return near.stream().noneMatch(places::contains);
		near.retainAll(places);
		if (near.isEmpty()) return true;
		Set<Pos> kept = near.stream().filter(grid::standable).collect(Collectors.toCollection(LinkedHashSet::new));
		// Every way from elsewhere to what is gone led through one of those that are left around it. So when these hang together, all of it does.
		if (kept.isEmpty() || !isOne(grid, kept)) return false;
		near.removeAll(kept);
		places.removeAll(near);
		Deque<Pos> next = new ArrayDeque<>(kept);
		while (!next.isEmpty()) {
			Pos from = next.remove();
			for (Moves.Move move : grid.steps(from).moves()) {
				if (grid.delay(null, from, move.to()) == Double.POSITIVE_INFINITY || places.contains(move.to())) continue;
				if (grid.swims(move.to())) return false;
				places.add(move.to());
				next.add(move.to());
			}
		}
		return true;
	}
}
