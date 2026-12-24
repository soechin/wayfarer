package wayfarer.client.world;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import wayfarer.core.observe.NearbyList;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Finds the blocks worth telling the AI about: what it may want to gather, use or keep away from. Everything else, such as
 * stone, dirt and leaves, would only bury them. Cost: of a block that is missing here the AI learns only when it looks for it
 * with {@link BlockSearch}.
 */
public final class NotableBlocks {
	private static final List<TagKey<Block>> GROUPS = List.of(BlockTags.OVERWORLD_NATURAL_LOGS, BlockTags.IRON_ORES,
		BlockTags.COPPER_ORES, BlockTags.GOLD_ORES, BlockTags.FIRE, BlockTags.BEDS, BlockTags.ANVIL, BlockTags.PORTALS,
		BlockTags.ALL_SIGNS);
	/** Those that vanilla has no group for, or no name for the group in {@link BlockTags}. */
	private static final Set<Block> SINGLE = Set.of(Blocks.CRIMSON_STEM, Blocks.WARPED_STEM, Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE,
		Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE, Blocks.DIAMOND_ORE,
		Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE, Blocks.NETHER_QUARTZ_ORE, Blocks.ANCIENT_DEBRIS,
		Blocks.WATER, Blocks.LAVA, Blocks.OBSIDIAN, Blocks.CRAFTING_TABLE, Blocks.FURNACE, Blocks.BLAST_FURNACE, Blocks.SMOKER,
		Blocks.ENCHANTING_TABLE, Blocks.BOOKSHELF, Blocks.SUGAR_CANE, Blocks.GRINDSTONE, Blocks.SMITHING_TABLE, Blocks.STONECUTTER,
		Blocks.BREWING_STAND, Blocks.NETHER_WART, Blocks.STRAW_BED, Blocks.END_PORTAL_FRAME, Blocks.MELON, Blocks.PUMPKIN,
		Blocks.LECTERN);
	/**
	 * Those worth a visit only when they are fully grown. Cost: a field that still grows is not listed, but found by {@link BlockSearch}.
	 * Nether wart is not among them, because a fortress has it freshly planted ({@code NetherFortressPieces.CastleStalkRoom}), and there the
	 * AI has to find it.
	 */
	private static final Set<Block> CROPS = Set.of(Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS, Blocks.SWEET_BERRY_BUSH,
		Blocks.COCOA);

	private NotableBlocks() {
	}

	/** Every notable block at most {@code radius} blocks from {@code at}, seen or not, by the distance from block to block. */
	public static List<NearbyList.Thing> near(Level level, BlockPos at, int radius) {
		List<NearbyList.Thing> found = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(-radius, -radius, -radius), at.offset(radius, radius, radius))) {
			if (pos.distSqr(at) > radius * radius) continue;
			BlockState state = level.getBlockState(pos);
			if (notable(state)) found.add(new NearbyList.Thing(BlockSurroundings.id(state), pos.getX(), pos.getY(), pos.getZ()));
		}
		return found;
	}

	private static boolean notable(BlockState state) {
		return SINGLE.contains(state.getBlock()) || Containers.is(state) || GROUPS.stream().anyMatch(state::is)
			|| CROPS.contains(state.getBlock()) && ripe(state);
	}

	/** Vanilla: a crop grows until its {@code age} is the highest that this kind has ({@code CropBlock.isMaxAge} and {@code MAX_AGE} of the others). */
	private static boolean ripe(BlockState state) {
		Property<?> age = state.getBlock().getStateDefinition().getProperty("age");
		return state.getValue(age).equals(age.getPossibleValues().getLast());
	}
}
