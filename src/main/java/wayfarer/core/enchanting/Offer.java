package wayfarer.core.enchanting;

import wayfarer.core.result.Kv;

/**
 * One of the three offers of an enchanting table, as the server tells it.
 *
 * @param option 1 to 3, from top to bottom. Vanilla: it is also how many levels and lapis lazuli it costs
 *               ({@code EnchantmentMenu.clickMenuButton})
 * @param level  the level that the player needs for it, or 0 when there is no such offer
 * @param shows  the one enchantment that the game shows of those the item would get, such as {@code sharpness:2}, or null for none
 */
public record Offer(int option, int level, String shows) {
	/**
	 * Whether the player can take it. Vanilla: some items, such as a fishing rod, get no enchantment for a low level. The table then still
	 * asks for that level, but nothing happens ({@code EnchantmentMenu.clickMenuButton}).
	 */
	boolean isThere() {
		return level > 0 && shows != null;
	}

	String line() {
		return Kv.of("option=" + option).put("needs_level", level).put("costs_levels", option).put("costs_lapis", option).put("shows", shows).toString();
	}
}
