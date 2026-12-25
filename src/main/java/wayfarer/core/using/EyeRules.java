package wayfarer.core.using;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Set;

/** When an ender eye that is thrown shows no way to a stronghold. */
public final class EyeRules {
	/** Vanilla: the dimensions without strongholds. Those of a data pack can have some, so there it is tried. */
	private static final Set<String> WITHOUT_STRONGHOLDS = Set.of("minecraft:the_nether", "minecraft:the_end");

	private EyeRules() {
	}

	/** Why no eye may be thrown in a dimension, or null. */
	public static ToolResult refusal(String dimension) {
		return !WITHOUT_STRONGHOLDS.contains(dimension) ? null : ToolResult.error(ErrorCode.NOT_ALLOWED,
			"an ender_eye does not fly in " + dimension.replace("minecraft:", "") + ", because strongholds are only in the overworld",
			"throw it in the overworld");
	}

	/** The answer when the server has let none fly. Vanilla ({@code EnderEyeItem.use}): then it uses up none. */
	public static ToolResult noneFlew() {
		return ToolResult.error(ErrorCode.NOT_USED, "the ender_eye did not fly and was not used up: the server knows no stronghold here, or does not allow it",
			"tell the user, then go on with something else; a world made without structures has no strongholds");
	}

	/** The answer when the eye was gone too soon, or never in sight. */
	public static ToolResult unclear() {
		return ToolResult.error(ErrorCode.NOT_USED, "the ender_eye was thrown, but not in sight for long enough to tell the way",
			"go to another place with goto, then call use again");
	}
}
