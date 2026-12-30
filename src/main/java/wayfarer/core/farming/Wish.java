package wayfarer.core.farming;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/**
 * What the AI wants of a field.
 *
 * @param crop      what to plant where the ground is empty, or null for nothing
 * @param again     whether to plant the same again where a crop is harvested
 * @param keepsRipe whether ripe crops stay where they are
 */
public record Wish(Crop crop, boolean again, boolean keepsRipe) {
	/** Instead of an item, for nothing to be planted at all. */
	public static final String NOTHING = "none";
	private static final String VANILLA = "minecraft:";
	private static final String WRITE = "write one of these: ";

	/**
	 * What the arguments mean, for which there is no {@link #refusal}.
	 *
	 * @param plant the item to plant, {@link #NOTHING}, or null when the AI has left it out
	 */
	public static Wish of(String plant, boolean keepsRipe) {
		return new Wish(plant == null ? null : Crop.ofSeed(id(plant)), !NOTHING.equals(plant), keepsRipe);
	}

	/**
	 * Whether a place that an earlier call has harvested still gets the same again. Design choice: what the AI names now comes before that once there is
	 * nothing to plant the same again with, because then the place would stay empty although there is something for it. Cost: the field is mixed there.
	 *
	 * @param hasSeeds whether the player carries what is planted for the crop that was there
	 */
	public boolean goesOnWith(boolean hasSeeds) {
		return again && (crop == null || hasSeeds);
	}

	/** Why the AI cannot mean that, or null. The arguments are those of {@link #of}. */
	public static ToolResult refusal(String plant, boolean keepsRipe) {
		boolean nothing = plant == null || plant.equals(NOTHING);
		if (nothing) {
			return !keepsRipe ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "leave_ripe=true with nothing to plant leaves nothing to do",
				"name in plant what to plant, one of these: " + Crop.SEEDS + "; or leave out leave_ripe to harvest");
		}
		String id = id(plant);
		if (Crop.ofSeed(id) != null) return null;
		Crop crop = Crop.ofBlock(id);
		if (crop != null) return ToolResult.error(ErrorCode.INVALID_ARGUMENT, id + " is planted with the item " + crop.seed(), "write plant=" + crop.seed());
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "farm does not plant " + id, WRITE + Crop.SEEDS + ", " + NOTHING + "; place anything else with place_block");
	}

	private static String id(String item) {
		return item.startsWith(VANILLA) ? item.substring(VANILLA.length()) : item;
	}
}
