package wayfarer.core.using;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

/** What a bucket and a glass bottle may not be used for, besides what holds for every block that is placed ({@code PlaceRules}). */
public final class BucketRules {
	private static final String WATER = "water";
	private static final String LAVA = "lava";
	private static final String ELSEWHERE = "pick another place";

	private BucketRules() {
	}

	/**
	 * The answer when an empty bucket or bottle is to take what is no source for it.
	 *
	 * @param item    {@code bucket}, which takes water and lava, or what takes only water
	 * @param there   what is there, such as {@code water at 1,2,3}
	 * @param flows   whether that is something that the item takes, which flows then
	 * @param sources what the player sees nearby that the item takes, written the same way
	 */
	public static ToolResult noSource(String item, String there, boolean flows, List<String> sources) {
		boolean lavaToo = item.equals("bucket");
		return ToolResult.error(ErrorCode.NOT_ALLOWED, there + (flows ? " flows, and a " + item + " takes only a source"
			: " is no source of water" + (lavaToo ? " or lava" : "")),
			!sources.isEmpty() ? "use the " + item + " on a source that you see: " + String.join(", ", sources)
				: flows ? "go along it with goto to where it comes from, then use the " + item + " on the source there"
				: "call get_surroundings: it tells where water " + (lavaToo ? "and lava are" : "is"));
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
