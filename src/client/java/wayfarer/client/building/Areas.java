package wayfarer.client.building;

import wayfarer.core.nav.Area;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * The areas of one world. In each of them the player gets from every place to every other, so that it is the same from wherever in it they begin: to look for
 * one takes long at a large building, and is done once. Client thread only.
 */
final class Areas {
	/** One of them, with a place where the player is away from the building, or null when there is none. */
	private static final class Part {
		private final Area area;
		private Pos outside;

		private Part(Area area) {
			this.area = area;
		}

		/** Looks for such a place unless the last one still is one, as most of them stay for long. */
		private void look(Predicate<Pos> isOutside) {
			if (outside != null && area.places().contains(outside) && isOutside.test(outside)) return;
			outside = area.places().stream().filter(isOutside).findFirst().orElse(null);
		}
	}

	/** Null for each that is of no use any more. */
	private final List<Part> parts = new ArrayList<>();
	/** Where the player gets to who begins in some of them, also over a pillar. */
	private final Map<BitSet, Set<Pos>> reached = new HashMap<>();
	/** Where something has come or gone since the areas were looked at. */
	private final Set<Pos> changed = new HashSet<>();

	/**
	 * Where the player gets to from any of these places. Those from which they do not get away are left out, unless they get away from none.
	 *
	 * @param world     how it is now, for a player who goes {@link Grid#andBack}
	 * @param onTop     where a player is by then who was in one of the places before something came to it
	 * @param isOutside whether they are away from the building there
	 * @param andUp     the same places with those to which they get over a pillar
	 */
	Set<Pos> from(Grid world, Collection<Pos> places, UnaryOperator<Pos> onTop, Predicate<Pos> isOutside, UnaryOperator<Set<Pos>> andUp) {
		if (!changed.isEmpty()) {
			parts.replaceAll(part -> part == null || !part.area.change(world, changed) ? null : part);
			parts.forEach(part -> {
				if (part != null) part.look(isOutside);
			});
			reached.clear();
			changed.clear();
		}
		BitSet open = new BitSet();
		BitSet closed = new BitSet();
		for (Pos place : places) {
			int part = part(place);
			Pos on = part < 0 ? onTop.apply(place) : place;
			// Most of the places are in an area as they are, so that nothing of the world has to be looked at for them.
			if (part < 0 && !world.standable(on)) continue;
			if (part < 0) part = part(on);
			if (part < 0) {
				part = parts.size();
				Part found = new Part(Area.around(world, on));
				found.look(isOutside);
				parts.add(found);
			}
			(parts.get(part).outside == null ? closed : open).set(part);
		}
		return open.isEmpty() ? all(closed) : reached.computeIfAbsent(open, some -> andUp.apply(all(some)));
	}

	/** Takes note that something has come to these places, or gone from there. */
	void changed(Collection<Pos> blocks) {
		changed.addAll(blocks);
	}

	/** In which of them that place is, or -1. */
	private int part(Pos place) {
		for (int i = 0; i < parts.size(); i++) if (parts.get(i) != null && parts.get(i).area.places().contains(place)) return i;
		return -1;
	}

	private Set<Pos> all(BitSet some) {
		Set<Pos> all = new LinkedHashSet<>();
		some.stream().forEach(part -> all.addAll(parts.get(part).area.places()));
		return all;
	}
}
