package wayfarer.core.mining;

import wayfarer.core.items.Room;
import wayfarer.core.nav.Body;
import wayfarer.core.observe.Durability;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.FloorBlocks;

/** What {@code mine} refuses before the first block, so that no ore is wasted and no building taken for a tree. */
public final class MineRules {
	/**
	 * How many blocks the player places under their own feet at most to reach the logs of a tree. Derived: whoever is thrown off, as by the arrow
	 * of a skeleton, falls no deeper than does no harm. Cost: from the ground the player reaches the first 7 logs of a trunk (4.5 blocks from eyes
	 * 1.62 high), so of trees with more than 10, such as large jungle trees, the rest is left.
	 */
	public static final int MAX_PILLAR = Body.MAX_DROP;

	private MineRules() {
	}

	/** The answer to a block that is neither an ore nor a log. */
	public static ToolResult notLode(String block) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "mine takes only ores and the logs of trees, not " + block,
			"to break this block, call break_block; to find ores and logs, call find_blocks");
	}

	/**
	 * The answer to logs on which no leaves have grown. Design choice: they are taken for a part of a building. Cost: that is wrong for a tree that lies
	 * on the ground, and for logs that are left of one whose leaves are gone.
	 */
	public static ToolResult noTree(String log) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "no leaves grow on this " + log + ", so it may be a part of a building",
			"to get wood, call mine at a log with leaves around it; to take this one all the same, call break_block");
	}

	/**
	 * The answer when the block would drop nothing.
	 *
	 * @param tool the simplest tool that is good enough, or null if none of vanilla is
	 */
	public static ToolResult noTool(Lode lode, String tool) {
		return ToolResult.error(ErrorCode.NO_ITEM, "with what you carry, " + lode.name() + " would break and drop nothing"
			+ (tool == null ? "" : "; you need a " + tool + " or a better one"), "craft one first, then call mine again");
	}

	/** The answer when the only tool with which the block drops something is to be repaired. */
	public static ToolResult wornOut(Lode lode) {
		return ToolResult.error(ErrorCode.NO_ITEM, "the only tool you carry with which " + lode.name() + " drops anything is about to break, and one"
			+ " that is enchanted or made of diamond or netherite keeps its last " + Durability.LAST_USES + " uses for a repair",
			"repair it with anvil, or craft another one, then call mine again");
	}

	/** The answer to a player who swims. Design choice: they would dig five times slower there and be carried away. Cost: a vein in water takes break_block. */
	public static ToolResult inWater() {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "you are in water, and mine needs a floor to stand on", "call goto to a place on the shore first, then call mine again");
	}

	/**
	 * Why a block stays because what it drops would be lost, or null.
	 *
	 * @param lava the lava below it, as {@code lava at 1,2,3}, or null if there is none
	 */
	public static String lost(Lode lode, String lava) {
		return lava == null ? null : "the " + lode.drop() + " from it would fall into " + lava;
	}

	/**
	 * Why a log stays that the player gets at from nowhere.
	 *
	 * @param blocks whether they carry any for a pillar
	 */
	public static String tooHigh(boolean blocks) {
		return "no place to walk to was found from which you see and reach it" + (blocks ? ", also not on a pillar of " + MAX_PILLAR + " blocks"
			: ", and you carry no block to stand on, such as " + FloorBlocks.ALL.getFirst());
	}

	/** The answer when the inventory has no room for a single one. */
	public static ToolResult noRoom(Lode lode) {
		return ToolResult.error(ErrorCode.NOT_MINED, "there is no room for " + lode.drop() + " in the inventory", Room.MAKE);
	}
}
