package wayfarer.client.building;

import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The areas of one world. In each of them the player gets from every place to every other, so that it is the same from wherever in it they begin: to look for
 * one takes long at a large building, and is done once. Client thread only.
 */
final class Areas {
	/**
	 * Derived: how far below the feet, and above them, a block can be that changes where one step leads. Whoever jumps from two blocks below it hits it with
	 * the head, and whoever is two above it steps down onto it.
	 */
	private static final int STEP = 2;

	/** @param isOpen whether the player gets away from the building in it */
	private record Area(Set<Pos> places, boolean isOpen) {
	}

	/** Null for each that is to be looked for again. */
	private final List<Area> areas = new ArrayList<>();
	/** Where the player gets to who begins in some of them, also over a pillar. */
	private final Map<BitSet, Set<Pos>> reached = new HashMap<>();

	/**
	 * Where the player gets to from any of these places. Those from which they do not get away are left out, unless they get away from none.
	 *
	 * @param isOutside whether they are away from the building there
	 * @param around    the places to which they get from one, and back
	 * @param andUp     the same places with those to which they get over a pillar
	 */
	Set<Pos> from(Collection<Pos> places, Predicate<Pos> isOutside, Function<Pos, Set<Pos>> around, UnaryOperator<Set<Pos>> andUp) {
		BitSet open = new BitSet();
		BitSet closed = new BitSet();
		for (Pos place : places) {
			int area = area(place);
			if (area < 0) {
				Set<Pos> all = around.apply(place);
				if (all.isEmpty()) continue;
				area = areas.size();
				areas.add(new Area(all, all.stream().anyMatch(isOutside)));
			}
			(areas.get(area).isOpen() ? open : closed).set(area);
		}
		return open.isEmpty() ? all(closed) : reached.computeIfAbsent(open, some -> andUp.apply(all(some)));
	}

	/** Takes note that these blocks have come or gone in that world. The areas that come near none of them stay as they are. */
	void changed(Collection<Pos> blocks) {
		Set<Pos> near = blocks.stream().flatMap(block -> IntStream.rangeClosed(-STEP, STEP).mapToObj(block::up))
			.flatMap(place -> Stream.concat(Stream.of(place), place.beside().stream())).collect(Collectors.toSet());
		areas.replaceAll(area -> area == null || near.stream().anyMatch(area.places()::contains) ? null : area);
		reached.clear();
	}

	/** In which of them that place is, or -1. */
	private int area(Pos place) {
		for (int i = 0; i < areas.size(); i++) if (areas.get(i) != null && areas.get(i).places().contains(place)) return i;
		return -1;
	}

	private Set<Pos> all(BitSet some) {
		Set<Pos> all = new LinkedHashSet<>();
		some.stream().forEach(area -> all.addAll(areas.get(area).places()));
		return all;
	}
}
