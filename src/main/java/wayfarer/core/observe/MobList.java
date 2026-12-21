package wayfarer.core.observe;

import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lists nearby mobs one species per line, hostile species first and then by the distance of each species' nearest
 * member, so a crowd of one kind never hides a single one of another.
 */
public final class MobList {
	/**
	 * Design choice: enough lines to cover a busy farm or a mob fight without filling the reply. Cost: the farthest
	 * species are only counted in {@code more=}.
	 */
	public static final int MAX_SPECIES = 8;

	public enum Kind {
		HOSTILE, PASSIVE;

		String label() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** One mob: its species id, kind, and position. */
	public record Mob(String species, Kind kind, double x, double y, double z) {
	}

	private MobList() {
	}

	/** One line per species as seen from (x, y, z), plus a {@code more=} line when species were left out. */
	public static List<String> lines(double x, double y, double z, List<Mob> mobs) {
		Map<String, List<Mob>> bySpecies = new LinkedHashMap<>();
		for (Mob m : mobs) bySpecies.computeIfAbsent(m.kind().label() + " " + m.species(), _ -> new ArrayList<>()).add(m);
		Comparator<Mob> nearer = Comparator.comparingDouble(m -> distance(x, y, z, m));
		List<List<Mob>> groups = new ArrayList<>(bySpecies.values());
		for (List<Mob> g : groups) g.sort(nearer);
		groups.sort(Comparator.<List<Mob>, Kind>comparing(g -> g.getFirst().kind())
			.thenComparing(g -> g.getFirst(), nearer)
			.thenComparing(g -> g.getFirst().species()));

		List<String> lines = new ArrayList<>();
		for (List<Mob> g : groups.subList(0, Math.min(groups.size(), MAX_SPECIES))) {
			Mob m = g.getFirst();
			lines.add(Kv.of(m.kind().label()).put("species", m.species())
				.put("n", g.size() > 1 ? g.size() : null)
				.put("pos", (long) Math.floor(m.x()) + "," + (long) Math.floor(m.y()) + "," + (long) Math.floor(m.z()))
				.put("dir", Compass.toward(m.x() - x, m.z() - z))
				.put("dist", Math.round(distance(x, y, z, m))).toString());
		}
		if (groups.size() > MAX_SPECIES) lines.add(Kv.of("more").put("species", groups.size() - MAX_SPECIES).toString());
		return lines;
	}

	private static double distance(double x, double y, double z, Mob m) {
		double dx = m.x() - x, dy = m.y() - y, dz = m.z() - z;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}
}
