package wayfarer.core.observe;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.result.Kv;

import java.util.Comparator;
import java.util.List;

/**
 * An effect on the player, such as poison.
 *
 * @param level 0 for the weakest, as vanilla counts
 * @param ticks how long it still lasts, or {@link #ENDLESS}
 */
public record Effect(String id, int level, int ticks) {
	/** More than any that ends. */
	public static final int ENDLESS = Integer.MAX_VALUE;

	/** How long it still lasts, as it is written in replies, such as {@code 90s}. */
	public String lasts() {
		return ticks == ENDLESS ? "forever" : Math.round((double) ticks / WaitLimits.SECOND) + "s";
	}

	/** A line for each, by their ids, with the strength only when it is more than the weakest. */
	public static List<String> lines(List<Effect> effects) {
		return effects.stream().sorted(Comparator.comparing(Effect::id))
			.map(effect -> Kv.of(effect.id).put("level", effect.level > 0 ? effect.level + 1 : null).put("left", effect.lasts()).toString()).toList();
	}
}
