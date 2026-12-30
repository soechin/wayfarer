package wayfarer.core.mining;

import wayfarer.core.items.Room;
import wayfarer.core.observe.Durability;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.HelperBlocks;

/** What {@code mine} refuses before the first block, so that no ore is wasted and no building taken for a tree. */
public final class MineRules {
	private MineRules() {
	}

	/** The answer to a block that is neither an ore nor a log. */
	public static ToolResult notLode(String block) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "with x, y and z, mine takes only ores and the logs of trees, not " + block,
			"to gather ground or rock such as stone, call mine with block and count; to break this one block, call break_block; to find ores and logs, call find_blocks");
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
	 * @param block id of the block
	 * @param tool  the simplest tool that is good enough, or null if none of vanilla is
	 */
	public static ToolResult noTool(String block, String tool) {
		return ToolResult.error(ErrorCode.NO_ITEM, "with what you carry, " + block + " would break and drop nothing"
			+ (tool == null ? "" : "; you need a " + tool + " or a better one"), "craft one first, then call mine again");
	}

	/** The answer when the only tool with which the block drops something is to be repaired. */
	public static ToolResult wornOut(String block) {
		return ToolResult.error(ErrorCode.NO_ITEM, "the only tool you carry with which " + block + " drops anything is about to break, and one"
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
		return "no place to walk to was found from which you see and reach it" + (blocks ? ", also not on a pillar of " + HelperBlocks.MAX_PILLAR + " blocks"
			: ", and you carry no block to stand on, such as " + FloorBlocks.ALL.getFirst());
	}

	/** The answer when the inventory has no room for what a single one drops. */
	public static ToolResult noRoom(String drop) {
		return ToolResult.error(ErrorCode.NOT_MINED, "there is no room for " + drop + " in the inventory", Room.MAKE);
	}
}
