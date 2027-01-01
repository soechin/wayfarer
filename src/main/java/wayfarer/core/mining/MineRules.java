package wayfarer.core.mining;

import wayfarer.core.items.Room;
import wayfarer.core.observe.Durability;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.HelperBlocks;
import wayfarer.core.road.Timber;

/** What {@code mine} refuses before the first block, so that no ore is wasted and no building taken for a tree. */
public final class MineRules {
	/** What the AI is told to get for a pillar. Dirt of all {@link wayfarer.core.road.FloorBlocks}, because it is near every tree and gone the soonest without a tool. */
	static final String PILLAR = HelperBlocks.MAX_PILLAR + " blocks such as dirt";

	private static final String NOWHERE = "no place to walk to was found from which you see and reach it";

	private MineRules() {
	}

	/** The answer to a block that is neither an ore nor a log. */
	public static ToolResult notLode(String block) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "with x, y and z, mine takes only ores and the logs of trees, not " + block,
			"to gather ground or rock such as stone, call mine with block and count; to break this one block, call break_block; to find ores and logs, call find_blocks");
	}

	/**
	 * The answer to logs that may be a part of a building, or null for a tree. Design choice: those on which no leaves have grown are taken for one. Cost: that is
	 * wrong for a tree that lies on the ground, and for logs that are left of one whose leaves are gone.
	 *
	 * @param log  id of the one that the AI has named
	 * @param logs all that are connected with it
	 */
	public static ToolResult noTree(String log, Timber logs) {
		String doubt = logs.doubt("this " + log);
		String other = logs.leaves() ? "at another tree, which touches nothing that may be built" : "at a log with leaves around it";
		return doubt == null ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, doubt, "to get wood, call mine " + other + "; to take this one all the same, call break_block");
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

	/**
	 * The answer when the only tool with which the block drops something is to be repaired.
	 *
	 * @param chosen whether the AI has chosen it, so that the player may carry others
	 */
	public static ToolResult wornOut(String block, boolean chosen) {
		return ToolResult.error(ErrorCode.NO_ITEM, "the only tool " + (chosen ? "of those you have chosen" : "you carry") + " with which " + block
			+ " drops anything is about to break, and one that is enchanted or made of diamond or netherite keeps its last " + Durability.LAST_USES
			+ " uses for a repair", "repair it with anvil, or " + (chosen ? "choose" : "craft") + " another one, then call mine again");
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
	 * Why a log stays that the player gets at from nowhere. Design choice: the logs of the tree are nothing to stand on, because nobody fells a tree by putting
	 * it up again. Cost: the AI has to get other blocks for the upper ones.
	 *
	 * @param blocks whether the player would get at one with more blocks for a pillar than they carry
	 */
	public static String tooHigh(boolean blocks) {
		return NOWHERE + ", " + (blocks ? "and you carry too few blocks to stand on; with " + PILLAR
			+ " in the inventory, mine gets higher" : "also not on a pillar of " + HelperBlocks.MAX_PILLAR + " blocks");
	}

	/** The same when the player does not even get to below it, as from a closed house, so that the way is what is missing. */
	public static String cutOff() {
		return NOWHERE + "; mine opens no doors, and goes down only where you can jump up again";
	}

	/** The answer when the inventory has no room for what a single one drops. */
	public static ToolResult noRoom(String drop) {
		return ToolResult.error(ErrorCode.NOT_MINED, "there is no room for " + drop + " in the inventory", Room.MAKE);
	}
}
