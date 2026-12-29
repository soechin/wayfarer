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
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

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

	/**
	 * Those of these places whose blocks never get another one to be placed against, whichever comes first, because each of them waits for the next one, such as a ring of hoppers.
	 *
	 * @param places those that need a block
	 * @param held   whether there is something already to place the block against
	 * @param holds  whether the block of the first place can be placed against that of the second one, which is beside it
	 */
	public static Set<Pos> neverHeld(Collection<Pos> places, Predicate<Pos> held, BiPredicate<Pos, Pos> holds) {
		Deque<Pos> come = new ArrayDeque<>(places.stream().filter(held).toList());
		Set<Pos> never = new HashSet<>(places);
		come.forEach(never::remove);
		while (!come.isEmpty()) {
			Pos holder = come.remove();
			for (Pos next : around(holder)) {
				if (!never.contains(next) || !holds.test(next, holder)) continue;
				never.remove(next);
				come.add(next);
			}
		}
		return never;
	}

	/**
	 * Whether a block can come to a place before all those that wait for it, because a row of others leads there from what stands already. Otherwise nobody
	 * waits for it, or none of them would ever come, such as the lamp under a ceiling and the part of the ceiling around the block that holds it.
	 *
	 * @param holders the places of what can hold it
	 * @param solid   whether there is a block to place others against
	 * @param comes   whether a block is still to come to that place
	 * @param waits   whether that one waits for the block
	 */
	public static boolean comesFirst(Pos place, Collection<Pos> holders, Predicate<Pos> solid, Predicate<Pos> comes, Predicate<Pos> waits) {
		Set<Pos> seen = new HashSet<>(holders);
		seen.add(place);
		Deque<Pos> row = new ArrayDeque<>(holders);
		while (!row.isEmpty()) {
			Pos holder = row.remove();
			if (solid.test(holder)) return true;
			if (!comes.test(holder) || waits.test(holder)) continue;
			for (Pos next : around(holder)) if (seen.add(next)) row.add(next);
		}
		return false;
	}

	/**
	 * The shortest row of helper blocks over which a block gets one beside it to place it against, in the order in which they are placed; empty when none
	 * is short enough.
	 *
	 * @param place where the block goes itself
	 * @param last  the place beside it to which the row leads
	 * @param free  whether a helper block can be in a place
	 * @param held  whether there is something to place it against
	 * @param most  how many blocks the row has at most
	 */
	public static List<Pos> row(Pos place, Pos last, Predicate<Pos> free, Predicate<Pos> held, int most) {
		return IntStream.rangeClosed(1, most).mapToObj(length -> row(last, List.of(place), free, held, length)).filter(row -> !row.isEmpty()).findFirst().orElse(List.of());
	}

	/** @param after what comes after it already, the last one first */
	private static List<Pos> row(Pos block, List<Pos> after, Predicate<Pos> free, Predicate<Pos> held, int length) {
		if (after.contains(block) || !free.test(block)) return List.of();
		if (length == 1) return held.test(block) ? List.of(block) : List.of();
		List<Pos> then = Stream.concat(Stream.of(block), after.stream()).toList();
		for (Pos before : around(block)) {
			List<Pos> row = row(before, then, free, held, length - 1);
			if (!row.isEmpty()) return Stream.concat(row.stream(), Stream.of(block)).toList();
		}
		return List.of();
	}

	/** Whether there is a block beside that place, above it or below it. */
	public static boolean touches(Pos place, Predicate<Pos> solid) {
		return around(place).stream().anyMatch(solid);
	}

	/** The places on its six sides. */
	public static List<Pos> around(Pos place) {
		return List.of(place.offset(0, -1, 0), place.offset(0, 0, -1), place.offset(0, 0, 1), place.offset(-1, 0, 0), place.offset(1, 0, 0), place.offset(0, 1, 0));
	}
}
