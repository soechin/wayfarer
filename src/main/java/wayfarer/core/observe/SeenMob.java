package wayfarer.core.observe;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.NextStep;
import wayfarer.core.result.ToolResult;

/**
 * A mob around the player, as seen from where they stand.
 *
 * @param pos      the position of its feet, such as {@code 1,2,3}
 * @param distance how far it is from the player's eyes, in blocks
 * @param inSight  whether the player can click on it from here
 * @param blocker  what is in front of it when it is near enough, such as {@code oak_fence at 1,2,3}; otherwise null
 */
public record SeenMob(String pos, double distance, boolean inSight, String blocker) {
	/** What to say when there is none of a kind around. */
	public static ToolResult none(String kind) {
		return none(kind, kind);
	}

	/**
	 * The same for those of a kind that have a name of their own.
	 *
	 * @param name such as {@code librarian}
	 * @param kind what find_mobs knows them as, such as {@code villager}
	 */
	public static ToolResult none(String name, String kind) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "there is no " + name + " near you", "call find_mobs with " + kind
			+ " to look for one farther away, then go beside it with goto; when it finds none, go somewhere else and call it again");
	}

	/** Whether that is why the player cannot click on it, rather than that something is in front of it. */
	public boolean isTooFar() {
		return blocker == null;
	}

	/**
	 * What to say when the player cannot click on it from here.
	 *
	 * @param purpose what for, such as {@code to use wheat on}
	 * @param reach   how far the player reaches from their eyes, in blocks
	 */
	public ToolResult outOfReach(String kind, String purpose, double reach) {
		if (blocker != null) {
			return ToolResult.error(ErrorCode.CANNOT_REACH, blocker + " is in front of the " + kind + " at " + pos,
				NextStep.from("a place from which nothing is between you and it"));
		}
		return tooFar(kind, purpose, "you reach " + reach + " blocks from your eyes");
	}

	/**
	 * What to say when it is too far away.
	 *
	 * @param limit how far away it may be, as a sentence
	 */
	public ToolResult tooFar(String kind, String purpose, String limit) {
		// Rounded up, so that it never looks as if it were near enough.
		return ToolResult.error(ErrorCode.CANNOT_REACH, "the next " + kind + " " + purpose + " is at " + pos + ", " + Math.ceil(distance * 10) / 10
			+ " blocks away; " + limit);
	}
}
