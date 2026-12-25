package wayfarer.core.going;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/**
 * A door that is closed.
 *
 * @param pos    its lower half
 * @param id     such as {@code oak_door}
 * @param closed what each half is now, with its leaf on one side
 * @param open   what each half is once the door is open, with its leaf on another side
 * @param byHand whether a click opens it, unlike an iron door
 * @param holds  what would come off or down when it opens, such as {@code wall_torch at 1,2,3}, or null
 */
public record Door(Pos pos, String id, Cell closed, Cell open, boolean byHand, String holds) {
	/** Whether one of its halves is there. */
	boolean has(Pos half) {
		return half.equals(pos) || half.equals(pos.up(1));
	}

	/**
	 * Whether its leaf is in the way of a player in the doorway, so that they have to open it.
	 *
	 * @param doorway the place in it
	 * @param before  the place that they come from, or null when they set out in the doorway
	 * @param after   the place that they go on to
	 */
	boolean bars(Pos doorway, Pos before, Pos after) {
		return isToward(closed, doorway, before) || isToward(closed, doorway, after);
	}

	/** Whether the leaf would be in that way when the door is open. */
	boolean barsWhenOpen(Pos doorway, Pos before, Pos after) {
		return isToward(open, doorway, before) || isToward(open, doorway, after);
	}

	/** Whether the leaf is on the side of the doorway that is toward this neighbor. */
	private static boolean isToward(Cell leaf, Pos doorway, Pos beside) {
		return beside != null && leaf.bars(beside.x() - doorway.x(), beside.z() - doorway.z());
	}

	/**
	 * Why the player does not open a door on the way that holds something, or null when it holds nothing. Design choice: a walk breaks nothing
	 * that somebody has put there. Cost: a torch on a door keeps goto out, until the AI has opened it with switch_block.
	 *
	 * @param holds what would come off or down with it, or null
	 */
	public static ToolResult refusal(String holds) {
		return holds == null ? null
			: ToolResult.error(ErrorCode.NOT_ALLOWED, holds + " would come off or down with it; switch_block opens it all the same");
	}

	/** Its lower half, as positions are written in replies. */
	String text() {
		return Coords.block(pos.x(), pos.y(), pos.z());
	}

	/** Such as {@code oak_door at 1,2,3}. */
	String name() {
		return id + " at " + text();
	}

	/**
	 * The answer to a player who wants to go into its doorway, and no farther.
	 *
	 * @param target as the player has named it, with a height or without
	 */
	public ToolResult noTarget(String target) {
		return ToolResult.error(ErrorCode.NO_PATH, target + " is not a place to stand, because the " + id + " there is closed",
			"pick a place in front of the door or behind it");
	}
}
