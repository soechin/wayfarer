package wayfarer.core.road;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Block ids (without {@code minecraft:}) that a road places. */
public final class FloorBlocks {
	/**
	 * In the order for a floor that hangs. Design choice: the first two are not natural, so that a later road does not dig them away. All but the last two
	 * withstand the fireball of a ghast. Derived from {@code ServerExplosion}: it can take away 1.3 at most, and the weakest of these blocks, basalt, takes
	 * (4.2 + 0.3) * 0.3 = 1.35, but dirt (0.5) and netherrack (0.4) less than 0.3. Cost: this uses up cobblestone that the player may need for something else.
	 */
	public static final List<String> ALL = List.of("cobblestone", "cobbled_deepslate", "andesite", "diorite", "granite", "tuff",
		"basalt", "blackstone", "end_stone", "dirt", "netherrack");
	/**
	 * In the order for the ground: the natural ones first. Design choice: players hardly need these for anything else. Cost: the road of a later call may
	 * dig them away, although that counts for more, see {@link Digging}. Measured outside the game on saved terrain, with such a call after each of 2,976
	 * roads: that cut 4 of them, as with cobblestone alone.
	 */
	static final List<String> ON_GROUND = Stream.of(true, false)
		.flatMap(natural -> ALL.stream().filter(id -> NaturalBlocks.ALL.contains(id) == natural)).toList();
	/** Vanilla: what blocks drop that do not drop themselves (their loot tables), which is as near to them as the player gets. */
	private static final Map<String, String> DROPS = Map.of("stone", "cobblestone", "deepslate", "cobbled_deepslate", "grass_block", "dirt",
		"podzol", "dirt", "mycelium", "dirt", "crimson_nylium", "netherrack", "warped_nylium", "netherrack");

	private FloorBlocks() {
	}

	/** What looks most like that block of all that a player gets by digging: what it drops. Not each of them is one that a road places. */
	public static String like(String id) {
		return DROPS.getOrDefault(id, id);
	}
}
