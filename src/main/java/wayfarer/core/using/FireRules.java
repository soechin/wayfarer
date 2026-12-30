package wayfarer.core.using;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/** What may not be lit, and where, besides what holds for every block that is placed ({@code PlaceRules}). */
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

	/**
	 * Why a block that burns by itself, such as a campfire or a candle, cannot be lit, or null.
	 *
	 * @param block such as {@code campfire at 1,2,3}
	 * @param burns whether it burns already
	 * @param wet   whether it is full of water
	 * @param harm  what it would do to the player, or null
	 */
	public static ToolResult itself(String block, boolean burns, boolean wet, String harm) {
		if (burns) return ToolResult.error(ErrorCode.NOT_ALLOWED, block + " burns already", "leave it as it is, or pick another one");
		if (wet) return ToolResult.error(ErrorCode.NOT_ALLOWED, block + " is full of water, in which it cannot burn", "place one where there is no water");
		return harm == null ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, harm, "call goto to a place beside it, then call it again");
	}
}
