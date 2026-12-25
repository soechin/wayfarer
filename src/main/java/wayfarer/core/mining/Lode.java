package wayfarer.core.mining;

import wayfarer.core.road.NaturalBlocks;

import java.util.Map;

/**
 * A kind of block of which {@code mine} takes all that are connected: an ore, or the logs of a tree.
 *
 * @param name what it is called in replies: the id of the ore outside deepslate, or that of the log
 * @param drop id of the item in it, which is what it drops without silk touch
 * @param tree whether it is a log
 */
public record Lode(String name, String drop, boolean tree) {
	/** Vanilla: the same ore in deepslate is another block, and drops the same. One vein can have both. */
	private static final String IN_DEEPSLATE = "deepslate_";
	/** Vanilla: each ore and what it drops, from the loot tables of the blocks. */
	private static final Map<String, String> ORES = Map.ofEntries(Map.entry("coal_ore", "coal"), Map.entry("iron_ore", "raw_iron"),
		Map.entry("copper_ore", "raw_copper"), Map.entry("gold_ore", "raw_gold"), Map.entry("redstone_ore", "redstone"),
		Map.entry("lapis_ore", "lapis_lazuli"), Map.entry("diamond_ore", "diamond"), Map.entry("emerald_ore", "emerald"),
		Map.entry("nether_quartz_ore", "quartz"), Map.entry("nether_gold_ore", "gold_nugget"), Map.entry("ancient_debris", "ancient_debris"));

	/** The one that the block with this id belongs to, or null if it is neither an ore nor a log. */
	public static Lode of(String id) {
		if (NaturalBlocks.LOGS.contains(id)) return new Lode(id, id, true);
		String ore = id.startsWith(IN_DEEPSLATE) ? id.substring(IN_DEEPSLATE.length()) : id;
		String drop = ORES.get(ore);
		return drop == null ? null : new Lode(ore, drop, false);
	}

	/** Whether the block with this id belongs to it. */
	public boolean has(String id) {
		return equals(of(id));
	}

	/** Whether one of its blocks drops the item with this id: what is in it, or with silk touch the block itself. */
	public boolean gives(String item) {
		return item.equals(drop) || has(item);
	}
}
