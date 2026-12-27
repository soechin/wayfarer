package wayfarer.core.placing;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Map;
import java.util.stream.Collectors;

/** What the AI is told about the blocks the player carries. */
public final class CarriedBlocks {
	/**
	 * How many blocks of a kind somebody has who can take as many as they like. Derived: a design has at most 32,768 places ({@code Blueprint}), so no call uses
	 * up that many, and those of all 1,000 or so kinds together still fit into an {@code int}.
	 */
	public static final int UNLIMITED = 1_000_000;
	/** Blocks that no item places, with the item that makes them when it is used. */
	private static final Map<String, String> USED = Map.of("water", "water_bucket", "lava", "lava_bucket", "fire", "flint_and_steel");

	private CarriedBlocks() {
	}

	/**
	 * Why {@code wanted} cannot be placed when the player has none, with what there is instead.
	 *
	 * @param carried how many the player carries of each block, by id
	 */
	public static String missing(String wanted, Map<String, Integer> carried) {
		if (carried.isEmpty()) return "you carry no " + wanted + ", nor any other block";
		return "you carry no " + wanted + "; the blocks you carry: "
			+ carried.entrySet().stream().map(block -> block.getKey() + " n=" + block.getValue()).collect(Collectors.joining(", "));
	}

	/** The same for one who can take every block there is: there is none of that name. */
	public static ToolResult unknown(String wanted) {
		String instead = instead(wanted);
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "no item " + wanted + " places a block",
			instead == null ? "write the id of the item that places it, such as oak_planks, torch or wheat_seeds" : instead);
	}

	/** The same when there is one, but the inventory is full of what must not be lost for it. */
	public static ToolResult noRoom(String wanted) {
		return ToolResult.error(ErrorCode.NO_ITEM, "there is no room in your inventory for " + wanted,
			"call drop with something that you no longer need, then call it again");
	}

	/** How many the player has, as the AI is told it. */
	public static String told(int carried) {
		return carried < UNLIMITED ? String.valueOf(carried) : "unlimited";
	}

	/** The next step when the player carries no {@code wanted}, or null for the usual one. */
	public static String instead(String wanted) {
		String item = USED.containsValue(wanted) ? wanted : USED.get(wanted);
		return item == null ? null : "call use with " + item;
	}
}
