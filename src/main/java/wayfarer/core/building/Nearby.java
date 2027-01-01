package wayfarer.core.building;

import wayfarer.core.nav.Cubes;
import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Some places in an order of their own, such as the nearest ones first, and those of them that are around a block, in the same order. A player gets to
 * thousands of places at a large building, so all of them are looked at only once, and not for each of its blocks.
 */
public final class Nearby implements Places {
	private final Cubes cubes = new Cubes();
	/** The how manieth each of them is. */
	private final Map<Pos, Integer> order = new HashMap<>();
	private final Collection<Pos> places;

	/** @param places each of them once. They stay as they are */
	public Nearby(Collection<Pos> places) {
		this.places = places;
		places.forEach(place -> {
			cubes.add(place);
			order.put(place, order.size());
		});
	}

	@Override
	public boolean has(Pos place) {
		return order.containsKey(place);
	}

	@Override
	public Stream<Pos> stream() {
		return places.stream();
	}

	@Override
	public List<Pos> between(Pos low, Pos high) {
		List<Pos> between = cubes.between(low, high);
		between.sort(Comparator.comparing(order::get));
		return between;
	}

	/** Whether these are the same places, in whichever order. */
	@Override
	public boolean equals(Object other) {
		return other instanceof Nearby nearby && order.keySet().equals(nearby.order.keySet());
	}

	@Override
	public int hashCode() {
		return order.keySet().hashCode();
	}
}
