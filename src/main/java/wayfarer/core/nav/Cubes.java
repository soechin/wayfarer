package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Places that are found by where they are. So what is around a block is known without a look at all of them, however large the building is. */
public final class Cubes {
	/** How long the cubes are to each side by which they are found, in blocks as a power of two. Any size does. */
	private static final int SIZE = 3;

	private final Map<Pos, Set<Pos>> cubes = new HashMap<>();

	private static Pos cube(Pos place) {
		return new Pos(place.x() >> SIZE, place.y() >> SIZE, place.z() >> SIZE);
	}

	public void add(Pos place) {
		cubes.computeIfAbsent(cube(place), _ -> new LinkedHashSet<>()).add(place);
	}

	/** Takes one away that is there. */
	public void remove(Pos place) {
		cubes.get(cube(place)).remove(place);
	}

	/** Those between these two corners. */
	public List<Pos> between(Pos low, Pos high) {
		List<Pos> between = new ArrayList<>();
		Pos first = cube(low);
		Pos last = cube(high);
		for (int x = first.x(); x <= last.x(); x++) {
			for (int y = first.y(); y <= last.y(); y++) {
				for (int z = first.z(); z <= last.z(); z++) {
					for (Pos place : cubes.getOrDefault(new Pos(x, y, z), Set.of())) if (isIn(place, low, high)) between.add(place);
				}
			}
		}
		return between;
	}

	/** Whether a place is between two corners. */
	public static boolean isIn(Pos place, Pos low, Pos high) {
		return place.x() >= low.x() && place.x() <= high.x() && place.y() >= low.y() && place.y() <= high.y() && place.z() >= low.z() && place.z() <= high.z();
	}
}
