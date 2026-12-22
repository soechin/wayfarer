package wayfarer.core.breaking;

import java.util.Set;

/**
 * The blocks of {@link NaturalBlocks} that drop an item only when broken with shears or silk touch. Vanilla's
 * {@code Player.hasCorrectToolForDrops} does not tell: it knows only the blocks that need a tool of some kind, such as stone.
 *
 * <p>Vanilla: {@code data/minecraft/loot_table/blocks/<id>.json}, with the conditions {@code tool/can_shear} and
 * {@code tool/can_silk_touch}. A client does not get these files from the server, so what they say is repeated here;
 * {@code BreakBlockGameTest} compares the two.
 *
 * <p>Fire, soul fire and powder snow are not here: they drop nothing with any tool, so nothing is lost with the wrong one.
 */
public final class SpecialDrops {
	private static final Set<String> SHEARS = Set.of("vine", "glow_lichen", "hanging_roots", "small_dripleaf", "nether_sprouts");
	private static final Set<String> SILK_TOUCH = Set.of("packed_ice", "blue_ice", "brittle_ice", "sculk", "sculk_vein",
		"small_amethyst_bud", "medium_amethyst_bud", "large_amethyst_bud", "mushroom_stem");
	private static final Set<String> EITHER = Set.of("bush", "short_dry_grass", "tall_dry_grass", "pale_hanging_moss");

	private SpecialDrops() {
	}

	/**
	 * Whether an item is enough to get what the block drops, as far as shears and silk touch matter.
	 *
	 * @param id        block id without {@code minecraft:}
	 * @param shears    whether the item is shears
	 * @param silkTouch whether it has silk touch
	 */
	public static boolean allow(String id, boolean shears, boolean silkTouch) {
		if (SHEARS.contains(id)) return shears;
		if (SILK_TOUCH.contains(id)) return silkTouch;
		return !EITHER.contains(id) || shears || silkTouch;
	}
}
