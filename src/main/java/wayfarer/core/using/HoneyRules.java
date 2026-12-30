package wayfarer.core.using;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/** When honey and honeycomb can be taken out of a beehive or a bee nest. */
public final class HoneyRules {
	/** Vanilla: {@code BeehiveBlock.MAX_HONEY_LEVELS}, below which {@code BeehiveBlock.useItemOn} gives nothing. */
	static final int FULL = 5;
	/** Vanilla: {@code CampfireBlock.SMOKE_DISTANCE}. */
	private static final int SMOKE = 5;

	private HoneyRules() {
	}

	/**
	 * Why nothing can or may be taken out of a block, or null.
	 *
	 * @param block such as {@code beehive at 1,2,3}
	 * @param honey its {@code honey_level}, or null when bees do not live in such a block
	 * @param smoke whether the smoke of a campfire keeps the bees calm
	 */
	public static ToolResult refusal(String item, String block, Integer honey, boolean smoke) {
		if (honey == null) return ToolResult.error(ErrorCode.NOT_ALLOWED, item + " does nothing to " + block, "name the position of a beehive or bee_nest");
		if (honey < FULL) {
			return ToolResult.error(ErrorCode.NOT_ALLOWED, block + " has honey_level=" + honey + ", and gives something only at " + FULL,
				"use another one, or call it again when its bees have filled it");
		}
		return smoke ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, "no campfire burns below " + block + ", so its bees would attack you",
			"place a campfire below it, at most " + SMOKE + " blocks down with only air between them, or light the one that is there with flint_and_steel; then call it"
				+ " again");
	}
}
