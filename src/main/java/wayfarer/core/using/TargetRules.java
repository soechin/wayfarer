package wayfarer.core.using;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.NextStep;
import wayfarer.core.result.ToolResult;

import java.util.Map;

/** Which blocks an item does something to. */
public final class TargetRules {
	/**
	 * What the items do that make another block of one, by the last word of their ids, to tell the AI what they are for. Vanilla:
	 * {@code data/minecraft/block_transformer}, {@code CampfireBlock}, {@code PumpkinBlock} and {@code BeehiveBlock}. Cost: a data pack can change the first,
	 * which this does not show.
	 */
	private static final Map<String, String> TRANSFORMS = Map.of(
		"hoe", "use it on another block: a hoe makes farmland of dirt, grass_block and dirt_path, and dirt of coarse_dirt and rooted_dirt",
		"axe", "use it on another block: an axe strips logs and wood, and takes wax or one step of rust off copper",
		"shovel", "use it on another block: a shovel makes dirt_path of grass_block, dirt, coarse_dirt, rooted_dirt, podzol and mycelium, and puts out a campfire"
			+ " that burns",
		"shears", "use it on something else: shears carve a pumpkin, take the wool of a sheep, and take honeycomb out of a full beehive or bee_nest",
		"honeycomb", "use it on another block: honeycomb waxes copper that has no wax yet");

	private TargetRules() {
	}

	/**
	 * Why an item makes no other block of one, which it does not.
	 *
	 * @param block     such as {@code stone at 1,2,3}
	 * @param cover     what lies on the block and alone keeps the item from working, written the same way, or null
	 * @param breakable whether the player may break that
	 */
	public static ToolResult transform(String item, String block, String cover, boolean breakable) {
		String nothing = item + " does nothing to " + block;
		if (cover != null) {
			return ToolResult.error(ErrorCode.NOT_ALLOWED, nothing + " with " + cover + " on it", (breakable ? "break that first, or " : "") + "pick another block");
		}
		return ToolResult.error(ErrorCode.NOT_ALLOWED, nothing, TRANSFORMS.getOrDefault(item.substring(item.lastIndexOf('_') + 1), "use it on another block"));
	}

	/**
	 * Why an item does nothing to a composter, or null.
	 *
	 * @param takes whether the composter takes the item, or is full, so that any item gets the bone meal out
	 */
	public static ToolResult composter(String item, String block, boolean takes) {
		return takes ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, item + " does nothing to " + block,
			"use a plant on it, such as wheat_seeds, a sapling or leaves; once it is full (level=8), any item gets the bone meal out");
	}

	/** The answer when the item works on the block, but not from below, and the player sees too little else of it. */
	public static ToolResult notFromBelow(String item, String block) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, item + " does nothing to the bottom of " + block + ", and you see too little of its other sides",
			NextStep.from("a place from which you see its top"));
	}

	/**
	 * Why bone meal does nothing to a block, or null.
	 *
	 * @param block such as {@code wheat at 1,2,3}
	 * @param plant whether it makes such blocks grow at all
	 * @param grows whether it does so with this one, as it is now
	 */
	public static ToolResult boneMeal(String block, boolean plant, boolean grows) {
		if (!plant) {
			return ToolResult.error(ErrorCode.NOT_ALLOWED, "bone_meal does nothing to " + block,
				"use it on something that grows, such as a crop, a sapling or a grass_block");
		}
		return grows ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, "bone_meal does nothing to " + block + " as it is now",
			"pick another one; this one may be fully grown, or have a block above it");
	}

	/**
	 * Why an ender eye cannot be put into a block, or null.
	 *
	 * @param block such as {@code end_portal_frame at 1,2,3}
	 * @param frame whether it is the frame of an end portal
	 * @param eye   whether it has an eye
	 */
	public static ToolResult enderEye(String block, boolean frame, boolean eye) {
		if (!frame) {
			return ToolResult.error(ErrorCode.NOT_ALLOWED, "an ender_eye goes only into an end_portal_frame, and not into " + block,
				"look for end_portal_frame with find_blocks; they are in strongholds");
		}
		return !eye ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, block + " has an eye already", "pick another frame");
	}
}
