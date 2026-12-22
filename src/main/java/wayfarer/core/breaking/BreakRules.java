package wayfarer.core.breaking;

/** Which blocks the AI may break. The one place that decides it, before the first hit and again while breaking. */
public final class BreakRules {
	/**
	 * What the rules need to know about a block.
	 *
	 * @param id          block id without {@code minecraft:}
	 * @param underBody   whether the player's body is above it, so that breaking it can drop the player
	 * @param fluid       the id of water or lava in the block or on one of its six sides, or null
	 * @param holds       a block that would fall off with it and is not in {@link NaturalBlocks}, as {@code torch at 1,2,3}, or null
	 * @param fallsOnBody a block that would come down on the player, such as gravel above it, as {@code gravel at 1,2,3}, or null
	 */
	public record Block(String id, boolean underBody, String fluid, String holds, String fallsOnBody) {
	}

	private BreakRules() {
	}

	/** Why the block must stay, or null if it may be broken. */
	public static String refusal(Block block) {
		if (!NaturalBlocks.ALL.contains(block.id())) {
			return block.id() + " is not on the list of natural blocks you may break; a player may have put it there";
		}
		if (block.underBody()) return "you are standing on it";
		if (block.fluid() != null) return "there is " + block.fluid() + " in or beside it, which would flow out";
		if (block.holds() != null) return "it holds up " + block.holds() + ", which is not a natural block";
		if (block.fallsOnBody() != null) return block.fallsOnBody() + " would fall on you";
		return null;
	}
}
