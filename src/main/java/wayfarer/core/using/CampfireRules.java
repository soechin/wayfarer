package wayfarer.core.using;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/** When food can be put onto a campfire, and how long it takes there. */
public final class CampfireRules {
	/**
	 * Vanilla: how long each piece takes, 600 game ticks ({@code cookingtime} of all {@code data/minecraft/recipe/*_from_campfire_cooking.json}). The server does
	 * not tell the client. Cost: a data pack can change it, which this does not show.
	 */
	public static final int SECONDS = 600 / WaitLimits.SECOND;

	private CampfireRules() {
	}

	/**
	 * Why a piece of food cannot be cooked on a block, or null.
	 *
	 * @param block    such as {@code campfire at 1,2,3}
	 * @param campfire whether that is a campfire
	 * @param burns    whether it burns
	 * @param full     how many pieces lie on it when no more fit, or null
	 */
	public static ToolResult refusal(String food, String block, boolean campfire, boolean burns, Integer full) {
		if (!campfire) return ToolResult.error(ErrorCode.NOT_ALLOWED, food + " does nothing to " + block, "name the position of a campfire that burns, to cook it");
		if (!burns) return ToolResult.error(ErrorCode.NOT_ALLOWED, block + " does not burn, so nothing cooks on it", "light it with flint_and_steel first");
		return full == null ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, full + " pieces lie on " + block + " already, and no more fit",
			"use another campfire, or call it again when one of them is done, which takes at most " + SECONDS + " seconds");
	}
}
