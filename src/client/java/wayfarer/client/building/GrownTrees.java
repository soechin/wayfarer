package wayfarer.client.building;

import net.minecraft.world.level.Level;
import wayfarer.client.road.Trees;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.mining.Lode;
import wayfarer.core.mining.Vein;
import wayfarer.core.nav.Pos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Which logs belong to trees that have grown. They stay known, because the leaves of a tree can be gone sooner than its logs. Client thread only. */
final class GrownTrees {
	private final Map<Pos, Boolean> logs = new HashMap<>();

	/** Forgets those that are gone or did not belong to a tree, which can have changed since the last call. */
	void lookAgain(Level level) {
		logs.entrySet().removeIf(log -> !log.getValue() || lode(level, log.getKey()) == null);
	}

	/** Whether the log there does, together with all that are connected with it. */
	boolean isGrown(Level level, Pos log) {
		Boolean known = logs.get(log);
		if (known != null) return known;
		Lode kind = lode(level, log);
		List<Pos> tree = Vein.around(log, List.of(), at -> kind.equals(lode(level, at)));
		boolean grown = tree.stream().anyMatch(at -> logs.getOrDefault(at, false) || Trees.hasLeaves(level, BlockSurroundings.at(at)));
		tree.forEach(at -> logs.put(at, grown));
		return grown;
	}

	private static Lode lode(Level level, Pos pos) {
		return Lode.of(BlockSurroundings.id(level.getBlockState(BlockSurroundings.at(pos))));
	}
}
