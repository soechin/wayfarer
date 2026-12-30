package wayfarer.core.breaking;

/**
 * Which blocks the AI must not break or switch because that would put the player in danger; what the block is does not matter. The one
 * place that decides it, before the first hit or click and again until it is done.
 */
public final class BreakRules {
	/**
	 * Derived: what comes down after a block is looked for so many blocks around it. A block that can be reached is at most 5 blocks
	 * from the eyes to a side (vanilla {@code Attributes.BLOCK_INTERACTION_RANGE}: 4.5, in creative mode 0.5 more), so everything
	 * over the body is nearer than this. Cost: what would start to fall farther away is not seen.
	 */
	public static final int NEAR = 6;

	/**
	 * What the rules need to know about a block.
	 *
	 * @param givesWay    when the player falls: a block under them that comes down as well, as {@code gravel at 1,2,3}, or null
	 * @param fall        what is bad about the player's fall, as {@code onto lava at 1,2,3}, or null if they do not fall or fall safely
	 * @param buries      whether the player's body is stuck in it, as after gravel fell on them
	 * @param fluid       water or lava that would flow out, as {@code lava in or beside it}, or null
	 * @param fallsOnBody a block that would come down on the player, such as gravel above it or floating beside it, as
	 *                    {@code gravel at 1,2,3}, or null
	 */
	public record Block(String givesWay, String fall, boolean buries, String fluid, String fallsOnBody) {
	}

	private BreakRules() {
	}

	/** Why the block must stay, or null if it may be broken. */
	public static String refusal(Block block) {
		if (block.givesWay() != null) return block.givesWay() + " would give way under you";
		if (block.fall() != null) return "you would fall " + block.fall();
		if (block.fluid() != null) return "there is " + block.fluid() + ", which would flow out";
		// Who is buried already suffocates, and gets free only by digging until nothing comes down any more.
		if (block.fallsOnBody() != null && !block.buries()) return block.fallsOnBody() + " would fall on you";
		return null;
	}

	/**
	 * The next step after the {@link #refusal} of a block that is to be broken, or null for the usual one, another block. What the player would fall
	 * from or be hit by depends on where they stand.
	 */
	public static String hint(Block block) {
		if (block.givesWay() != null || block.fall() != null) {
			return "to get down, call goto to the place where your feet are to be, or make_path when goto finds no way; to take this block, call goto to a place beside it, then call it again";
		}
		return block.fluid() != null ? null : "call goto to a place that is not below what would fall, then call it again";
	}
}
