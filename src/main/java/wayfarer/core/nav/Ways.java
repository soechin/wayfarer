package wayfarer.core.nav;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Where a player gets to from one place, however long that takes. It looks only as far as it is asked, and goes on from there the next time. Most steps lead back
 * as well, but not all: nobody jumps down onto a field that they get out of.
 */
public final class Ways {
	private final Grid grid;
	private final Entry start;
	/** Each that was found, with the one before it. Of a doorway there is one for each side from which one comes in, so at most four, and all else is found once. */
	private final Map<Entry, Entry> before = new HashMap<>();
	/** The first one in each place. */
	private final Map<Pos, Entry> found = new HashMap<>();
	private final Deque<Entry> open = new ArrayDeque<>();
	/** Where one step leads from each of those that were looked at. */
	private final Map<Entry, List<Entry>> next = new HashMap<>();
	private int visited;

	public Ways(Grid grid, Pos start) {
		this.grid = grid;
		this.start = new Entry(start, null);
		find(this.start, this.start);
	}

	/** Takes note of it, unless it is known already. */
	private void find(Entry entry, Entry from) {
		if (before.putIfAbsent(entry, from) != null) return;
		found.putIfAbsent(entry.place(), entry);
		open.add(entry);
	}

	/** Where one step leads from there. */
	private static List<Entry> next(Grid grid, Entry at) {
		List<Entry> all = new ArrayList<>();
		for (Moves.Move move : grid.steps(at.place()).moves()) {
			if (grid.delay(at.from(), at.place(), move.to()) < Double.POSITIVE_INFINITY) all.add(Entry.after(at.place(), move));
		}
		return all;
	}

	/**
	 * To which of some places one step leads whoever sets out there, or several over those of them that are left out.
	 *
	 * @param near    these places
	 * @param without which of them are left out
	 */
	public static Set<Pos> next(Grid grid, Pos from, Set<Pos> near, Predicate<Pos> without) {
		Set<Entry> all = new HashSet<>();
		Deque<Entry> open = new ArrayDeque<>(List.of(new Entry(from, null)));
		while (!open.isEmpty()) {
			for (Entry to : next(grid, open.remove())) {
				if (near.contains(to.place()) && all.add(to) && without.test(to.place())) open.add(to);
			}
		}
		return all.stream().map(Entry::place).filter(without.negate()).collect(Collectors.toSet());
	}

	private List<Entry> next(Entry at) {
		return next.computeIfAbsent(at, entry -> next(grid, entry));
	}

	/** Looks at one more place, but at no more than {@link PathFinder#MAX_VISITED}, where a doorway counts for each side from which they come in; answers whether there was one. */
	private boolean goOn() {
		if (open.isEmpty() || visited++ >= PathFinder.MAX_VISITED) return false;
		Entry at = open.remove();
		for (Entry to : next(at)) find(to, at);
		return true;
	}

	/** Whether the player gets there. */
	public boolean leadTo(Pos place) {
		while (!found.containsKey(place)) if (!goOn()) return false;
		return true;
	}

	/**
	 * Whether the player gets no more from here to {@code to}, or from there no more back to {@code from}, to which they get from here and back. It looks from
	 * both places in turn, so that it takes only as long as the smaller side is large.
	 */
	public boolean isCutFrom(Pos to, Pos from) {
		Ways back = new Ways(grid, to);
		while (!found.containsKey(to)) {
			if (!goOn() || !back.found.containsKey(from) && !back.goOn()) return !found.containsKey(to);
		}
		return false;
	}

	/**
	 * Whether the way that was found up to there leads back, too, so that they get from there to all of these places. To a start in a doorway none does: whoever
	 * comes in there can go on to fewer places than one who sets out in it.
	 */
	public boolean leadBackFrom(Pos place) {
		Entry way = found.get(place);
		if (way == null) return false;
		Entry at = new Entry(place, null);
		for (; !way.equals(start); way = before.get(way)) {
			Pos to = before.get(way).place();
			at = next(at).stream().filter(entry -> entry.place().equals(to)).findFirst().orElse(null);
			if (at == null) return false;
		}
		return at.equals(start);
	}
}
