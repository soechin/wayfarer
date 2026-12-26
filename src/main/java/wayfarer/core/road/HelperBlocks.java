package wayfarer.core.road;

import wayfarer.core.nav.Body;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * What the player places only to get at something, and takes away again.
 *
 * @param kinds the ids (without {@code minecraft:}) of what it can be
 * @param kept  the ids of what the player needs for something else, so that it is taken only when they carry nothing else of {@code kinds}
 */
public record HelperBlocks(List<String> kinds, Set<String> kept) {
	/**
	 * How many of them the player places under their own feet at most. Derived: whoever is thrown off, as by the arrow of a skeleton, falls no deeper
	 * than does no harm. Cost: from the ground the player reaches the first 7 logs of a trunk (4.5 blocks from eyes 1.62 high), so of trees with more
	 * than 10, such as large jungle trees, {@code mine} leaves the rest.
	 */
	public static final int MAX_PILLAR = Body.MAX_DROP;

	/**
	 * What they can take away the soonest of all that they carry, so that they do not stand up there hitting cobblestone with an axe for 10 seconds. Of
	 * two that take equally long, the one that comes first.
	 *
	 * @param ticks how long it takes to take away one with that id
	 */
	public Optional<String> choose(Predicate<String> carries, ToIntFunction<String> ticks) {
		return kinds.stream().filter(carries).min(Comparator.comparing((String id) -> kept.contains(id)).thenComparingInt(ticks));
	}
}
