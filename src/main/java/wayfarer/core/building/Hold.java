package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Which blocks of a building something holds, because each one is placed against another. */
public final class Hold {
	private Hold() {
	}

	/**
	 * With which of these places the row of blocks begins that leads to each of them, one beside the other: itself when there is something beside it already.
	 * Those that are not told touch nothing, nor others that do, so they can never be placed, whichever comes first.
	 *
	 * @param places those that need a block
	 * @param solid  whether there is a block to place others against
	 */
	public static Map<Pos, Pos> begins(Collection<Pos> places, Predicate<Pos> solid) {
		Set<Pos> floating = new HashSet<>(places);
		Map<Pos, Pos> begins = new HashMap<>();
		Deque<Pos> held = new ArrayDeque<>(places.stream().filter(place -> touches(place, solid)).toList());
		for (Pos place : held) {
			floating.remove(place);
			begins.put(place, place);
		}
		while (!held.isEmpty()) {
			Pos from = held.remove();
			for (Pos next : around(from)) {
				if (!floating.remove(next)) continue;
				begins.put(next, begins.get(from));
				held.add(next);
			}
		}
		return begins;
	}

	/** Whether there is a block beside that place, above it or below it. */
	public static boolean touches(Pos place, Predicate<Pos> solid) {
		return around(place).stream().anyMatch(solid);
	}

	/** The places on its six sides. */
	static List<Pos> around(Pos place) {
		return List.of(place.offset(0, -1, 0), place.offset(0, 0, -1), place.offset(0, 0, 1), place.offset(-1, 0, 0), place.offset(1, 0, 0), place.offset(0, 1, 0));
	}
}
