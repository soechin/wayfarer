package wayfarer.core.smelting;

import java.util.Map;

/** How long the fuels of vanilla burn. An item only names which of these times is its own, and the server does not send what they are. */
public final class BurnTimes {
	/** Vanilla: {@code data/minecraft/context_int_provider/cooking/time_*.json} in the jar, in game ticks, for a plain furnace. */
	private static final Map<String, Integer> TICKS = Map.ofEntries(
		Map.entry("minecraft:cooking/time_bamboo", 50),
		Map.entry("minecraft:cooking/time_blaze_rod", 2400),
		Map.entry("minecraft:cooking/time_boats", 1200),
		Map.entry("minecraft:cooking/time_coal", 1600),
		Map.entry("minecraft:cooking/time_coal_block", 16000),
		Map.entry("minecraft:cooking/time_dried_kelp_block", 4001),
		Map.entry("minecraft:cooking/time_dry_plants", 100),
		Map.entry("minecraft:cooking/time_hanging_signs", 800),
		Map.entry("minecraft:cooking/time_lava_bucket", 20000),
		Map.entry("minecraft:cooking/time_roots", 300),
		Map.entry("minecraft:cooking/time_wood_blocks", 300),
		Map.entry("minecraft:cooking/time_wood_items_extra_small", 100),
		Map.entry("minecraft:cooking/time_wood_items_large", 200),
		Map.entry("minecraft:cooking/time_wood_items_small", 300),
		Map.entry("minecraft:cooking/time_wood_slabs", 150),
		Map.entry("minecraft:cooking/time_wool", 100),
		Map.entry("minecraft:cooking/time_wool_carpets", 67),
		Map.entry("minecraft:cooking/time_wool_slabs", 50));

	private BurnTimes() {
	}

	/** Game ticks that a fuel burns in such a furnace with the time of this name, or 0 for one that vanilla does not have, as from a data pack. */
	public static int ticks(String name, FurnaceKind kind) {
		return kind.burns(TICKS.getOrDefault(name, 0));
	}
}
