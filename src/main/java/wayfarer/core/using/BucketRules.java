package wayfarer.core.using;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

/** What a bucket may not be used for, besides what holds for every block that is placed ({@code PlaceRules}). */
public final class BucketRules {
	private static final String WATER = "water";
	private static final String LAVA = "lava";
	private static final String ELSEWHERE = "pick another place";

	private BucketRules() {
	}

	/**
	 * The answer when an empty bucket is to take what is no source.
	 *
	 * @param there   what is there, such as {@code water at 1,2,3}
	 * @param flows   whether that is water or lava, which flows then
	 * @param sources what the player sees nearby that a bucket takes, written the same way
	 */
	public static ToolResult noSource(String there, boolean flows, List<String> sources) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, there + (flows ? " flows, and a bucket takes only a source" : " is no source of water or lava"),
			!sources.isEmpty() ? "use the bucket on a source that you see: " + String.join(", ", sources)
				: flows ? "go to where it comes from, and take it there" : "get_surroundings tells where water and lava are");
	}

	/**
	 * Why the fluid would be gone at once wherever it is poured, or null.
	 *
	 * @param here whether water evaporates where the player is, as in the nether
	 */
	public static ToolResult evaporates(String fluid, boolean here) {
		return !fluid.equals(WATER) || !here ? null
			: ToolResult.error(ErrorCode.NOT_ALLOWED, "water evaporates at once in this dimension", "use it in the overworld");
	}

	/**
	 * Why the fluid may not be poured into a place, or null. Lava that stays lava flows on and burns, so it may not.
	 *
	 * @param fluid   {@code water} or {@code lava}
	 * @param source  which of the two has a source in the place already, or null
	 * @param hardens whether water beside the place turns lava there into obsidian at once
	 */
	public static ToolResult pour(String fluid, String source, boolean hardens) {
		if (fluid.equals(source)) return ToolResult.error(ErrorCode.NOT_ALLOWED, fluid + " is already there", ELSEWHERE);
		if (fluid.equals(WATER) && LAVA.equals(source)) {
			return ToolResult.error(ErrorCode.NOT_ALLOWED, "the water would take the place of the lava there and make no obsidian of it",
				"pour it beside or above the lava, which turns the lava into obsidian");
		}
		return !fluid.equals(LAVA) || hardens ? null
			: ToolResult.error(ErrorCode.NOT_ALLOWED, "the lava would not turn into obsidian there, but flow on and burn things",
				"pour it where water is right above the place or on one of its four sides");
	}
}
