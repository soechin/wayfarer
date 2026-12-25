package wayfarer.core.smelting;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/** The blocks that smelt. Each is a furnace to the AI, and the answers name it by its block id. */
public enum FurnaceKind {
	FURNACE("furnace", 1),
	/** Takes ores, raw metal, and tools and armor of metal. */
	BLAST_FURNACE("blast_furnace", FurnaceKind.FASTER),
	/** Takes food. */
	SMOKER("smoker", FurnaceKind.FASTER);

	/**
	 * Vanilla: {@code cooking/fast_speed_multiplier} and {@code cooking/fast_burn_time_reduction_factor} in {@code data/minecraft} in the jar,
	 * for the blocks of the predicate {@code block/fast_cooking}. A fuel burns half as long there and makes everything twice as fast, so it is
	 * enough for as many items.
	 */
	private static final int FASTER = 2;

	private final String id;
	/** How many times as fast as in a plain furnace a fuel burns, and an item is done. */
	private final int speed;

	FurnaceKind(String id, int speed) {
		this.id = id;
		this.speed = speed;
	}

	/** The kind with this block id, or null if that is no furnace. */
	public static FurnaceKind of(String block) {
		return Arrays.stream(values()).filter(kind -> kind.id.equals(block)).findFirst().orElse(null);
	}

	public String id() {
		return id;
	}

	/** Game ticks that each item takes. */
	public int itemTicks() {
		return Furnace.ITEM_TICKS / speed;
	}

	/** Game ticks that something burns that burns for so many in a plain furnace. Vanilla rounds down. */
	int burns(int ticks) {
		return ticks / speed;
	}

	/**
	 * Why the item cannot be smelted in this kind of furnace, or null.
	 *
	 * @param takes every kind that takes the item
	 */
	public ToolResult refusal(String item, Set<FurnaceKind> takes) {
		if (takes.contains(this)) return null;
		String not = "a " + id + " does not smelt " + item;
		if (takes.isEmpty()) {
			return ToolResult.error(ErrorCode.NO_RECIPE, not, "name what goes in, such as raw_iron to get iron_ingot; to make something without a furnace, call craft");
		}
		return ToolResult.error(ErrorCode.NO_RECIPE, not + ", but a " + takes.stream().sorted().map(kind -> kind.id).collect(Collectors.joining(" or a "))
			+ " does", "name the position of one that does, or place one with place_block");
	}
}
