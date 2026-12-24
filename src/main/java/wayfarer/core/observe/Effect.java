package wayfarer.core.observe;

import wayfarer.core.control.WaitLimits;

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
}
