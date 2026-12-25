package wayfarer.core.observe;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lists what is near one kind per line, nearest kind first by the distance of each kind's nearest one, so a crowd of one kind
 * never hides a single one of another. Every kind is listed, because one left out could be the one that matters. Cost: a place
 * with many kinds, such as a large farm, makes a long reply.
 */
public final class NearbyList {
	/**
	 * Design choice: how far away mobs, items and blocks are listed: close enough to matter for the next few moves, far enough to see a mob
	 * before it reaches the player. Cost: those farther away are not listed.
	 */
	public static final int RADIUS = 16;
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
		Map<String, KindNearby> kinds = new LinkedHashMap<>();
		for (Thing t : things) kinds.computeIfAbsent(t.kind(), kind -> new KindNearby(kind, x, y, z)).add(t.count(), t.x(), t.y(), t.z());
		return lines(kinds.values());
	}

	/** One line for each of these kinds, but none for one of which there is nothing. */
	public static List<String> lines(Collection<KindNearby> kinds) {
		return kinds.stream().filter(kind -> !kind.none())
			.sorted(Comparator.comparingDouble(KindNearby::distance).thenComparing(KindNearby::kind)).map(KindNearby::line).toList();
	}
}
