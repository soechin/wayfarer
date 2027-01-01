package wayfarer.client.building;

import net.minecraft.world.level.Level;
import wayfarer.client.road.Trees;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.mining.Lode;
import wayfarer.core.mining.Vein;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.Timber;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Which logs belong to trees that have grown, see {@link Timber}. They stay known as long as they stand, because the leaves of a tree can be gone sooner than its logs. Cost: when
 * something else fells a tree of which some logs are known, and somebody builds with logs in the same places before the next look, these count as grown.
 * Client thread only.
 */
final class GrownTrees {
	/** Why each of them may be a part of a building, or null for those of a tree. */
	private final Map<Pos, String> logs = new HashMap<>();
	private int found;

	/** Forgets those that did not belong to a tree, which can have changed since the last call. */
	void lookAgain() {
		logs.values().removeIf(Objects::nonNull);
	}

	/** Forgets those that are gone, so that logs that somebody places there later do not count as grown. */
	void forgetGone(Level level) {
		logs.keySet().removeIf(log -> lode(level, log) == null);
	}

	/** Why the log there may be a part of a building, together with all that are connected with it, or null if they are of trees. */
	String doubt(Level level, Pos log) {
		if (logs.containsKey(log)) return logs.get(log);
		Lode kind = lode(level, log);
		List<Pos> tree = Vein.around(log, List.of(), at -> kind.equals(lode(level, at)));
		boolean known = tree.stream().anyMatch(at -> logs.containsKey(at) && logs.get(at) == null);
		String doubt = known ? null : Trees.timber(level, tree).doubt("it");
		tree.forEach(at -> logs.put(at, doubt));
		found++;
		return doubt;
	}

	/** How many trees were found so far. One more can say of a log that was known before that it has grown, too. */
	int found() {
		return found;
	}

	private static Lode lode(Level level, Pos pos) {
		return Lode.of(BlockSurroundings.id(level.getBlockState(BlockSurroundings.at(pos))));
	}
}
