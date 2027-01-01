package wayfarer.core.mining;

import wayfarer.core.result.Count;
import wayfarer.core.result.ToolResult;

/** How much one call to {@code mine} takes: as many blocks as the AI wants, and with the right tool all of what was begun. */
public final class Amount {
	/**
	 * Design choice: the AI may ask for as much as one stack has (vanilla: {@code Item.DEFAULT_MAX_STACK_SIZE}). Measured: with a diamond pickaxe, the time
	 * for one call is just enough for 64 blocks of stone. Cost: for more it calls again, also with a tool that is faster than that.
	 */
	public static final int MOST = 64;

	private Amount() {
	}

	/** Why it cannot be this number, or null. */
	public static ToolResult refusal(int count) {
		return Count.refusal("count", count, MOST);
	}

	/**
	 * Whether to dig one more block. Design choice: with the right tool a whole is worth more than the exact number, so that no half tree is left and a tunnel
	 * stays even. Without it each block takes so long that nobody digs one more than they need. Cost: with it the player gets more than was asked for.
	 *
	 * @param tool  whether the player digs with a tool that is made for it
	 * @param begun whether something is left of the vein, the tree or the row that they have begun with
	 */
	public static boolean goesOn(int mined, int count, boolean tool, boolean begun) {
		return mined < count || tool && begun;
	}

	/**
	 * What the AI is told when the player has dug without a tool that is made for the blocks, or null.
	 *
	 * @param missing id of the simplest tool that is, or null if they had one or there is none
	 */
	public static String slow(String missing) {
		return missing == null ? null : "without " + missing + " or better, each block takes longer, and mine stops as soon as it has count blocks";
	}
}
