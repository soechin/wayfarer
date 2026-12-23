package wayfarer.core.using;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/** Where fire may not be lit, besides what holds for every block that is placed ({@code PlaceRules}). */
public final class FireRules {
	/** Vanilla: soul fire does not spread, and in the frame of a nether portal there is the portal at once, and no fire. */
	private static final String SPREADS = "fire";

	private FireRules() {
	}

	/**
	 * Why nothing may be lit in a place, or null.
	 *
	 * @param lit   id of what is there then: {@code fire}, {@code soul_fire} or {@code nether_portal}
	 * @param burns a block that fire in the place would spread to, such as {@code oak_planks at 1,2,3}, or null
	 */
	public static ToolResult refusal(String lit, String burns) {
		return !lit.equals(SPREADS) || burns == null ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, "the fire would spread to " + burns,
			"light it at least 3 blocks beside or above what burns, or 6 below it");
	}
}
