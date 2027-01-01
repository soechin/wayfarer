package wayfarer.core.attacking;

import wayfarer.core.building.BlockLines;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Fall;
import wayfarer.core.nav.Fumes;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;

/** When the player does not get at an end crystal by hand, and what to say then and afterwards. */
public final class CrystalRules {
	/** Measured: the explosion costs a player who is hidden from it 1 health. Vanilla: half as much more on hard ({@code Player.hurtServer}). */
	private static final int COST = 2;
	private static final String AGAIN = "call attack with entity=end_crystal again";

	private CrystalRules() {
	}

	public static ToolResult none() {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "there is no end_crystal around you",
			"they are on top of the obsidian pillars around the middle of the end; when you are there, all of them may be gone");
	}

	/** Why the player is too weak for the explosion, or null. */
	public static ToolResult weak(double health) {
		return health > COST ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, "the explosion of an end_crystal costs you up to " + COST + " health, and you have "
			+ (int) Math.ceil(health), "eat, and when you have more than " + COST + ", " + AGAIN);
	}

	/** @param crystal where it is, such as {@code 1,2,3}, as for the others */
	public static ToolResult noRoom(String crystal) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "there is no room beside the end_crystal at " + crystal + " to hit it from behind a block",
			"go on with something else");
	}

	/** @param needed how many blocks the lowest way up takes */
	public static ToolResult fewBlocks(String crystal, int needed, int carried) {
		return ToolResult.error(ErrorCode.NO_ITEM, "to get up to the end_crystal at " + crystal + " takes " + needed + " blocks to stand on, and you carry " + carried,
			"get " + (needed - carried) + " more, such as end_stone, dirt, netherrack or cobblestone, then " + AGAIN);
	}

	/** @param most how many seconds a call may take */
	public static ToolResult slow(String crystal, int most) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "to get up to the end_crystal at " + crystal + " and down again would take longer than the " + most
			+ " seconds of a call with the tools and blocks that you carry",
			"get a pickaxe, which digs end_stone and cobblestone sooner, or dirt or netherrack to stand on, then " + AGAIN);
	}

	/**
	 * Why the player had better not climb that high while the dragon is around, or null. Measured in the real end: with nothing to break
	 * the fall, it pushed the player off in 5 of 6 climbs, each time to death. With a water_bucket nobody died of a fall in 12 rows of climbs, although it went on to do so.
	 *
	 * <p>Vanilla: what throws them off hurts them, too, and throws them up from there. Measured: a wing threw a player who stood on the ground up by 1.2 blocks, as
	 * derived. Cost: whoever is hit again in the air gets higher, and can still die of that fall.
	 *
	 * @param high how many blocks they would stand on
	 * @param blow what a blow of the head of the dragon costs them with what they wear, the hardest that can throw them off
	 */
	public static ToolResult deep(String crystal, int high, double blow, double health) {
		int cost = (int) Math.ceil(blow + Fall.damage(high + Body.rise(Falls.UP), Body.SAFE_FALL_DISTANCE));
		return cost < health ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, "the ender_dragon can throw you off the way up to the end_crystal at " + crystal + ", and its blow and"
			+ " the fall of " + high + " blocks cost you " + cost + " health together, and you have " + (int) Math.ceil(health) + " and no water_bucket to break the fall",
			"get a water_bucket, which is then poured out by itself when you fall, and " + AGAIN + ". To climb up all the same, although it may kill you, call it with anyway=true");
	}

	/** @param foot where the way up begins */
	public static ToolResult noWay(String crystal, String foot) {
		return ToolResult.error(ErrorCode.NO_PATH, "no walking route was found to " + foot + ", where the way up to the end_crystal at " + crystal + " begins",
			"go to that place with goto, then " + AGAIN);
	}

	/** When dragon's breath is on the way up, to the foot of the pillar or right above the player. */
	public static ToolResult breathing(String crystal) {
		return ToolResult.error(ErrorCode.NO_PATH, Fumes.IN_THE_WAY + " up to the end_crystal at " + crystal, Fumes.GOES_AWAY + AGAIN + ", or go on with something else");
	}

	/** When it is on the way down over the blocks of the way up, or on the way back to them. */
	public static ToolResult breathingBelow() {
		return ToolResult.error(ErrorCode.NO_PATH, Fumes.IN_THE_WAY + " down over the helper_blocks", Fumes.GOES_AWAY + "to come down and take them away, " + AGAIN);
	}

	/** When the walk to that place and the way up and down do not fit into one call. */
	public static ToolResult far(String crystal, String foot) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "the way up to the end_crystal at " + crystal + " begins at " + foot + ", too far away to get there, up and down again"
			+ " in one call", "go to that place with goto, then " + AGAIN);
	}

	/** Why the player does not hit it although they are up there. */
	public static ToolResult uncovered(String crystal) {
		return ToolResult.error(ErrorCode.NOT_KILLED, "no block hid you from the explosion of the end_crystal at " + crystal, AGAIN);
	}

	public static ToolResult missed(String crystal) {
		return ToolResult.error(ErrorCode.NOT_KILLED, "the end_crystal at " + crystal + " did not explode; something may have been in front of it", AGAIN);
	}

	/** When it is gone before the player has hit it. */
	public static ToolResult gone(String crystal) {
		return ToolResult.error(ErrorCode.NOT_KILLED, "something else let the end_crystal at " + crystal + " explode", "for another one, " + AGAIN);
	}

	/** When the player has lost the blocks on the way up. */
	public static ToolResult usedUp() {
		return ToolResult.error(ErrorCode.NO_ITEM, "you have no block left to get up to the end_crystal",
			"get more, such as end_stone, dirt, netherrack or cobblestone, then " + AGAIN);
	}

	/** When a part of the way up or down did not work, such as placing a block. What to do next after that alone is of no use to who wants the crystal. */
	public static ToolResult trouble(ToolResult part) {
		return ToolResult.error(ErrorCode.NOT_KILLED, part.reason(), AGAIN);
	}

	public static ToolResult movedOff() {
		return ToolResult.error(ErrorCode.NOT_KILLED, "something moved you off the way up to the end_crystal", AGAIN);
	}

	/**
	 * What an error has to say besides.
	 *
	 * @param killed  the end crystal that has exploded, or null
	 * @param helpers blocks of the way up that are still there
	 */
	public static String soFar(String killed, List<BlockLines.Block> helpers) {
		return (killed == null ? "" : "; the end_crystal at " + killed + " has exploded") + BlockLines.helpers(helpers);
	}

	/**
	 * The reply when it has exploded.
	 *
	 * @param left how many others are still there
	 * @param you  where the player is
	 * @param up   whether they still stand on blocks of the way up
	 */
	public static ToolResult killed(String crystal, int left, double health, String you, boolean up, List<BlockLines.Block> helpers) {
		Kv first = Kv.of("OK").put("killed", "end_crystal").put("pos", crystal).put("left", left).put("health", (int) Math.ceil(health)).put("you", you)
			.quote("hint", up ? "to come down from the helper_blocks, " + AGAIN : null);
		return ToolResult.ok(first + BlockLines.section("helper_blocks", BlockLines.of(helpers)));
	}
}
