package wayfarer.core.going;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Set;

/**
 * A door that is closed, or a closed trapdoor right above something to climb, which is a door for whoever climbs there.
 *
 * @param pos    its lower half, or the trapdoor
 * @param id     such as {@code oak_door}
 * @param closed what each half is now, with its leaf on one side, or the floor that a trapdoor is
 * @param open   what each half is once the door is open, with its leaf on another side, or what a trapdoor is then, which the player climbs on in when a ladder
 *               below it hangs on the side of its hinge
 * @param byHand whether a click opens it, unlike an iron door
 * @param plates the pressure plates beside it that open it for a player who stands on them
 * @param holds  what would come off or down when it opens, such as {@code wall_torch at 1,2,3}, or null
 */
public record Door(Pos pos, String id, Cell closed, Cell open, boolean byHand, Set<Pos> plates, String holds) {
	/** Whether it is a trapdoor. */
	public boolean isHatch() {
		return closed.kind() != Cell.Kind.DOORWAY;
	}

	/** Whether one of its halves is there. */
	boolean has(Pos half) {
		return half.equals(pos) || !isHatch() && half.equals(pos.up(1));
	}

	/** Whether the player gets through it once it is open. */
	boolean leadsOn() {
		return !isHatch() || open.kind() == Cell.Kind.CLIMBABLE;
	}

	/** The same trapdoor as if a click made it one that they climb on in, to find out whether it is what keeps them from the goal. */
	Door asIfItLedOn() {
		return new Door(pos, id, closed, leadsOn() ? open : Cell.climbable(0, 0), true, plates, holds);
	}

	/** Why that trapdoor stays closed, in words that follow its name, or null when the player opens it. */
	String staysClosed() {
		if (!leadsOn()) return " is in the way, open or closed: nobody climbs on in it without a ladder right below that hangs on the side of its hinge";
		return byHand ? null : " stays closed, because it does not open by hand";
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

	/** Whether it opens by itself for a player in that place, or for one who is in none, null. */
	boolean opensByItself(Pos place) {
		return place != null && plates.contains(place);
	}

	/** Whether a player in that place gets it open, one way or the other. */
	boolean opensFrom(Pos place) {
		return byHand || opensByItself(place);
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
	public ToolResult refusal(String holds) {
		if (holds == null) return null;
		return ToolResult.error(ErrorCode.NOT_ALLOWED, holds + " would come off or down with it" + (byHand ? "; switch_block opens it all the same" : ""));
	}

	/** Its lower half, as positions are written in replies. */
	public String text() {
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
