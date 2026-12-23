package wayfarer.core.placing;

import java.util.Map;
import java.util.stream.Collectors;

/** What the AI is told about the blocks the player carries. */
public final class CarriedBlocks {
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

	/** The next step when the player carries no {@code wanted}, or null for the usual one. */
	public static String instead(String wanted) {
		String item = USED.containsValue(wanted) ? wanted : USED.get(wanted);
		return item == null ? null : "call use with " + item;
	}
}
