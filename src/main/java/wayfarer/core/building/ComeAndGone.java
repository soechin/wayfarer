package wayfarer.core.building;

import wayfarer.core.nav.Cubes;
import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Places that come and go one by one, each with since when it is there. */
final class ComeAndGone implements Places {
	private final Cubes cubes = new Cubes();
	private final Map<Pos, Integer> since = new LinkedHashMap<>();
	private int time;

	/** Goes by whether each of these belongs to them now. One that did so before counts as new, because what one gets at from there can be something else now. */
	void look(Collection<Pos> places, Predicate<Pos> belongs) {
		time++;
		for (Pos place : places) {
			if (belongs.test(place)) {
				if (since.put(place, time) == null) cubes.add(place);
			} else if (since.remove(place) != null) {
				cubes.remove(place);
			}
		}
	}

	@Override
	public boolean has(Pos place) {
		return since.containsKey(place);
	}

	@Override
	public Stream<Pos> stream() {
		return since.keySet().stream();
	}

	@Override
	public List<Pos> between(Pos low, Pos high) {
		return cubes.between(low, high);
	}

	@Override
	public int time() {
		return time;
	}

	@Override
	public boolean hasGrown(Pos low, Pos high, int since) {
		return since < time && between(low, high).stream().anyMatch(place -> this.since.get(place) > since);
	}
}
