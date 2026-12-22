package wayfarer.core.breaking;

/** Which blocks the AI may break. The one place that decides it, before the first hit and again while breaking. */
public final class BreakRules {
	/**
	 * What the rules need to know about a block.
	 *
	 * @param id          block id without {@code minecraft:}
	 * @param underBody   whether the player's body is above it, so that breaking it can drop the player
	 * @param buries      whether the player's body is stuck in it, as after gravel fell on them
	 * @param fluid       water or lava that would flow out, as {@code lava in or beside it}, or null
	 * @param holds       a block that would fall off with it and is not in {@link NaturalBlocks}, as {@code torch at 1,2,3}, or null
	 * @param fallsOnBody a block that would come down on the player, such as gravel above it or floating beside it, as
	 *                    {@code gravel at 1,2,3}, or null
	 */
	public record Block(String id, boolean underBody, boolean buries, String fluid, String holds, String fallsOnBody) {
	}

	private BreakRules() {
	}

	/** Why the block must stay, or null if it may be broken. */
	public static String refusal(Block block) {
		if (!NaturalBlocks.ALL.contains(block.id())) {
			return block.id() + " is not on the list of natural blocks you may break; a player may have put it there";
		}
		if (block.underBody()) return "it is below you, so you could fall";
		if (block.fluid() != null) return "there is " + block.fluid() + ", which would flow out";
		if (block.holds() != null) return "it holds up " + block.holds() + ", which is not a natural block";
		// Who is buried already suffocates, and gets free only by digging until nothing comes down any more.
		if (block.fallsOnBody() != null && !block.buries()) return block.fallsOnBody() + " would fall on you";
		return null;
	}
}
