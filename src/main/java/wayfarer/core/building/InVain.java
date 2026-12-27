package wayfarer.core.building;

import wayfarer.core.nav.Body;
import wayfarer.core.nav.Pos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * What the player could not do from where, although it had seemed so, such as a block that they do not see from the top of a pillar after all. Nobody goes
 * there again for the same until a block of the work has come or gone in reach, because only then it can be different.
 */
public final class InVain {
	/** How far a block can be from the feet so that it matters there. Derived: the hand gets that far from the eyes, which are less than a body above the feet. */
	private final double near;
	/** For each place, with the feet on top of a pillar when there is one, the blocks that could not be done from there. */
	private final Map<Pos, Set<Pos>> blocks = new HashMap<>();

	/** @param range how far the hand gets from the eyes, in blocks */
	public InVain(double range) {
		near = range + Body.HEIGHT;
	}

	/** Takes note of it. */
	public void add(Pos feet, Pos block) {
		blocks.computeIfAbsent(feet, _ -> new HashSet<>()).add(block);
	}

	public boolean has(Pos feet, Pos block) {
		return blocks.getOrDefault(feet, Set.of()).contains(block);
	}

	/** Takes note that a block of the work has come or gone. One that only helps with it changes nothing, or whoever puts up a pillar would forget why not to. */
	public void changed(Pos block) {
		blocks.keySet().removeIf(feet -> feet.straight(block) <= near);
	}

	/** Forgets all of it, for a last try. */
	public void clear() {
		blocks.clear();
	}
}
