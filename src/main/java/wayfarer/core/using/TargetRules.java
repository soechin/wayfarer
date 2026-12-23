package wayfarer.core.using;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/** Which blocks bone meal and ender eyes do something to. */
public final class TargetRules {
	private TargetRules() {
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
			"it may be fully grown, or have a block above it; pick another one");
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
				"end_portal_frame blocks are in strongholds");
		}
		return !eye ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, block + " has an eye already", "pick another frame");
	}
}
