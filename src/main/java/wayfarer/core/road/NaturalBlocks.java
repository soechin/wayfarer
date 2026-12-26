package wayfarer.core.road;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Block ids (without {@code minecraft:}) that a road may dig through without being asked, because the world itself makes them.
 * Every other block may have been put there by a player. Cost: what players build of these, such as a log cabin or a wall of dirt,
 * counts as natural, too.
 *
 * <p>Left out although the world makes them: obsidian, which portals are built of; ice, which turns into water; budding
 * amethyst and suspicious sand and gravel, which are lost when broken; infested stone, which lets silverfish out; nether gold ore,
 * which makes the piglins around angry when broken; sculk sensors, shriekers and catalysts; creaking hearts; plants that grow only
 * in or on water; cocoa, which players grow on logs; and most of what players also make to store or build with, such as raw iron
 * blocks, bone blocks, potent sulfur and mossy cobblestone. What is common in the world stays in, such as sandstone and glowstone.
 */
public final class NaturalBlocks {
	/** Why one stays that carries something else, after the name of that. */
	public static final String GOES_WITH_IT = " would come off or down with it";
	/** What the ground is made of besides rock. */
	public static final Set<String> GROUND = Set.of("dirt", "coarse_dirt", "rooted_dirt", "grass_block", "podzol", "mycelium", "mud",
		"muddy_mangrove_roots", "moss_block", "pale_moss_block", "crimson_nylium", "warped_nylium", "sand", "red_sand", "gravel", "clay",
		"snow", "snow_block", "powder_snow", "packed_ice", "blue_ice", "brittle_ice", "icicle", "ice_crystal",
		"soul_sand", "soul_soil", "sculk", "sculk_vein");
	/** What the rock is made of besides ore, and what grows on it. */
	public static final Set<String> STONE = Set.of("stone", "granite", "diorite", "andesite", "tuff", "deepslate", "calcite",
		"dripstone_block", "pointed_dripstone", "sulfur", "sulfur_spike", "cinnabar", "sandstone", "red_sandstone", "terracotta",
		"white_terracotta", "yellow_terracotta", "orange_terracotta", "red_terracotta", "brown_terracotta", "light_gray_terracotta",
		"netherrack", "basalt", "smooth_basalt", "blackstone", "magma_block", "glowstone", "end_stone", "amethyst_block", "small_amethyst_bud",
		"medium_amethyst_bud", "large_amethyst_bud", "amethyst_cluster");
	private static final Set<String> ORES = Set.of("coal_ore", "deepslate_coal_ore", "iron_ore", "deepslate_iron_ore", "copper_ore",
		"deepslate_copper_ore", "gold_ore", "deepslate_gold_ore", "redstone_ore", "deepslate_redstone_ore", "lapis_ore",
		"deepslate_lapis_ore", "diamond_ore", "deepslate_diamond_ore", "emerald_ore", "deepslate_emerald_ore",
		"nether_quartz_ore", "ancient_debris");
	/** The logs of trees, and the stems of the huge fungi in the Nether, which grow like trees. */
	public static final Set<String> LOGS = Set.of("oak_log", "spruce_log", "birch_log", "jungle_log", "acacia_log", "dark_oak_log",
		"mangrove_log", "cherry_log", "pale_oak_log", "poplar_log", "crimson_stem", "warped_stem");
	/** What else trees, huge fungi and huge mushrooms are made of. */
	public static final Set<String> TREES = Set.of("mangrove_roots", "oak_leaves", "spruce_leaves", "birch_leaves", "jungle_leaves",
		"acacia_leaves", "dark_oak_leaves", "mangrove_leaves", "cherry_leaves", "pale_oak_leaves", "azalea_leaves", "flowering_azalea_leaves", "red_poplar_leaves", "orange_poplar_leaves",
		"yellow_poplar_leaves", "mangrove_propagule", "nether_wart_block", "warped_wart_block", "shroomlight", "brown_mushroom_block",
		"red_mushroom_block", "mushroom_stem", "shelf_mushroom");
	private static final Set<String> PLANTS = Set.of("short_grass", "tall_grass", "fern", "large_fern", "dead_bush", "bush",
		"red_shrub", "firefly_bush", "short_dry_grass", "tall_dry_grass", "leaf_litter", "vine", "cave_vines", "cave_vines_plant",
		"glow_lichen", "hanging_roots", "brown_mushroom", "red_mushroom", "cactus", "cactus_flower", "sugar_cane", "bamboo", "sweet_berry_bush",
		"pumpkin", "melon", "big_dripleaf", "big_dripleaf_stem", "small_dripleaf", "azalea", "flowering_azalea", "moss_carpet",
		"pale_moss_carpet", "pale_hanging_moss", "crimson_roots", "warped_roots", "nether_sprouts", "weeping_vines",
		"weeping_vines_plant", "twisting_vines", "twisting_vines_plant", "crimson_fungus", "warped_fungus", "chorus_plant", "chorus_flower",
		"spore_blossom", "cobweb", "fire", "soul_fire");
	private static final Set<String> FLOWERS = Set.of("dandelion", "poppy", "blue_orchid", "allium", "azure_bluet", "red_tulip",
		"orange_tulip", "white_tulip", "pink_tulip", "oxeye_daisy", "cornflower", "lily_of_the_valley", "open_eyeblossom",
		"closed_eyeblossom", "sunflower", "lilac", "peony", "rose_bush", "pink_petals", "wildflowers");

	/** Every id in the table. */
	public static final Set<String> ALL = Stream.of(GROUND, STONE, ORES, LOGS, TREES, PLANTS, FLOWERS).flatMap(Set::stream)
		.collect(Collectors.toUnmodifiableSet());

	private NaturalBlocks() {
	}
}
