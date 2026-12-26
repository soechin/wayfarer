package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * How high the blocks reach that lie right on top of each other and are all still to be dug, also those that were found to be out of reach: what is below
 * these carries them.
 */
public final class Columns {
	private final Map<Pos, Integer> tops = new HashMap<>();

	/** @param blocks all that are still to be dug */
	public Columns(Collection<Pos> blocks) {
		List<Pos> fromTheTop = blocks.stream().sorted(Comparator.comparingInt(Pos::y).reversed()).toList();
		for (Pos pos : fromTheTop) tops.put(pos, tops.getOrDefault(pos.up(1), pos.y()));
	}

	/** Whether the block is one of them. */
	public boolean has(Pos block) {
		return tops.containsKey(block);
	}

	public boolean isEmpty() {
		return tops.isEmpty();
	}

	/** Whether another one of them lies on top of it. */
	public boolean carries(Pos block) {
		return has(block) && has(block.up(1));
	}

	/** Whether a player whose feet are that high can begin with the block, so that nothing of what it carries is left in the air. */
	public boolean mayBegin(int feet, Pos block) {
		return !DigOrder.isTooHigh(feet, tops.getOrDefault(block, block.y()));
	}
}
