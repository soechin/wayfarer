package wayfarer.core.road;

import wayfarer.core.nav.Body;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;

/**
 * What the player places only to get at something, and takes away again.
 *
 * @param kinds the ids (without {@code minecraft:}) of what it can be
 * @param spare how many of a kind the player carries that are for nothing else. Not all that they take away again comes back to them: cobblestone drops
 *              nothing without a pickaxe, and what drops can fall to where nobody picks it up
 */
public record HelperBlocks(List<String> kinds, ToIntFunction<String> spare) {
	/**
	 * How many of them the player places under their own feet at most. Derived: whoever is thrown off, as by the arrow of a skeleton, falls no deeper
	 * than does no harm. Cost: from the ground the player reaches the first 7 logs of a trunk (4.5 blocks from eyes 1.62 high), so of trees with more
	 * than 10, such as large jungle trees, {@code mine} leaves the rest.
	 */
	public static final int MAX_PILLAR = Body.MAX_DROP;

	/** How many the player can place, whatever kind they are of. */
	public int all() {
		return kinds.stream().mapToInt(spare).sum();
	}

	/**
	 * What they can take away the soonest, so that they do not stand up there hitting cobblestone with an axe for 10 seconds. Of two that take equally
	 * long, the one that comes first.
	 *
	 * @param ticks how long it takes to take away one with that id
	 */
	public Optional<String> choose(ToIntFunction<String> ticks) {
		return kinds.stream().filter(id -> spare.applyAsInt(id) > 0).min(Comparator.comparingInt(ticks));
	}
}
