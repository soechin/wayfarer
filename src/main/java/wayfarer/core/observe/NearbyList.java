package wayfarer.core.observe;

import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Lists what is near one kind per line, nearest kind first by the distance of each kind's nearest one, so a crowd of one kind
 * never hides a single one of another. Every kind is listed, because one left out could be the one that matters. Cost: a place
 * with many kinds, such as a large farm, makes a long reply.
 */
public final class NearbyList {
	/**
	 * Design choice: as many as the logs of a common oak, 4 to 6 (vanilla {@code worldgen/feature/oak.json}: base_height 4,
	 * height_rand_a 2), so that one look is enough to cut it down. Cost: of the others only the number is known.
	 */
	public static final int MAX_EACH = 6;

	/** One thing: its kind, such as the id of a species, how many it stands for, as a pile of items does, and its position. */
	public record Thing(String kind, int count, double x, double y, double z) {
		/** A single one. */
		public Thing(String kind, double x, double y, double z) {
			this(kind, 1, x, y, z);
		}
	}

	private NearbyList() {
	}

	/** One line per kind as seen from (x, y, z). */
	public static List<String> lines(double x, double y, double z, List<Thing> things) {
		Map<String, List<Thing>> byKind = new LinkedHashMap<>();
		for (Thing t : things) byKind.computeIfAbsent(t.kind(), _ -> new ArrayList<>()).add(t);
		Comparator<Thing> nearer = Comparator.comparingDouble(t -> distance(x, y, z, t));
		List<List<Thing>> groups = new ArrayList<>(byKind.values());
		for (List<Thing> g : groups) g.sort(nearer);
		groups.sort(Comparator.<List<Thing>, Thing>comparing(List::getFirst, nearer).thenComparing(g -> g.getFirst().kind()));

		List<String> lines = new ArrayList<>();
		for (List<Thing> g : groups) {
			Thing t = g.getFirst();
			int n = g.stream().mapToInt(Thing::count).sum();
			lines.add(Kv.of(t.kind())
				.put("n", n > 1 ? n : null)
				.put("pos", pos(t))
				.put("dir", Compass.toward(t.x() - x, t.z() - z))
				.put("dist", Math.round(distance(x, y, z, t)))
				.put("others", g.size() > 1 ? others(g) : null).toString());
		}
		return lines;
	}

	/** The positions of the next nearest ones. */
	private static String others(List<Thing> group) {
		return group.stream().skip(1).limit(MAX_EACH - 1).map(NearbyList::pos).collect(Collectors.joining(";"));
	}

	private static String pos(Thing t) {
		return Coords.block(t.x(), t.y(), t.z());
	}

	private static double distance(double x, double y, double z, Thing t) {
		double dx = t.x() - x, dy = t.y() - y, dz = t.z() - z;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}
}
