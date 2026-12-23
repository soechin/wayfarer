package wayfarer.core.using;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/** Which items {@code use} works with. */
public final class UseRules {
	/** Their ids, without {@code minecraft:}. */
	private static final Set<String> USABLE = Set.of("bucket", "water_bucket", "lava_bucket", "flint_and_steel", "bone_meal", "ender_eye");

	private UseRules() {
	}

	/**
	 * Why the item cannot be used, whatever it is for, or null.
	 *
	 * @param carried ids of all that the player carries
	 * @param tool    the tool that the item is for instead, or null
	 */
	public static ToolResult refusal(String item, Collection<String> carried, String tool) {
		List<String> usable = carried.stream().filter(USABLE::contains).distinct().toList();
		String list = String.join(", ", usable);
		if (!USABLE.contains(item)) {
			return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "use does not work with " + item
				+ (usable.isEmpty() ? ", nor with anything else you carry" : "; of what you carry it works with: " + list),
				tool == null ? "name another item" : "call " + tool + " for it");
		}
		if (carried.contains(item)) return null;
		return ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + item + (usable.isEmpty() ? ", nor anything else to use" : "; you carry to use: " + list),
			"use something you carry, or get it first");
	}
}
