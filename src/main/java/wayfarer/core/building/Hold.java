package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Which blocks of a building something holds, because each one is placed against another. */
public final class Hold {
	private Hold() {
	}

	/**
	 * Those that can never be placed, whichever comes first: they touch nothing that is there, nor others that do, one behind the other.
	 *
	 * @param places those that need a block
	 * @param solid  whether there is a block to place others against
	 */
	public static Set<Pos> floating(Collection<Pos> places, Predicate<Pos> solid) {
		Set<Pos> floating = new HashSet<>(places);
		Deque<Pos> held = new ArrayDeque<>(places.stream().filter(place -> touches(place, solid)).toList());
		floating.removeAll(held);
		while (!held.isEmpty()) {
			for (Pos next : around(held.remove())) if (floating.remove(next)) held.add(next);
		}
		return floating;
	}

	/** Whether there is a block beside that place, above it or below it. */
	public static boolean touches(Pos place, Predicate<Pos> solid) {
		return around(place).stream().anyMatch(solid);
	}

	/** Which of the others comes first, so that others and then {@code place} can follow, each beside the one before; null when none leads to it, or it needs none. */
	public static Pos before(Pos place, Collection<Pos> others, Predicate<Pos> solid) {
		if (touches(place, solid)) return null;
		Set<Pos> left = new HashSet<>(others);
		left.remove(place);
		Deque<Pos> next = new ArrayDeque<>(List.of(place));
		while (!next.isEmpty()) {
			for (Pos beside : around(next.remove())) {
				if (!left.remove(beside)) continue;
				if (touches(beside, solid)) return beside;
				next.add(beside);
			}
		}
		return null;
	}

	private static List<Pos> around(Pos place) {
		return List.of(place.offset(0, -1, 0), place.offset(0, 0, -1), place.offset(0, 0, 1), place.offset(-1, 0, 0), place.offset(1, 0, 0), place.offset(0, 1, 0));
	}
}
