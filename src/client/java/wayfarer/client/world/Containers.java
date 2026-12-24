package wayfarer.client.world;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/**
 * The blocks in which players keep their things. The AI calls each of them a chest. Design choice: without those that do something with
 * what is in them, such as hoppers and dispensers. Cost: the AI cannot look into these.
 */
public final class Containers {
	/** Those that vanilla has no group for. */
	private static final Set<Block> SINGLE = Set.of(Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.ENDER_CHEST, Blocks.BARREL);

	private Containers() {
	}

	public static boolean is(BlockState state) {
		return SINGLE.contains(state.getBlock()) || state.is(BlockTags.COPPER_CHESTS) || state.is(BlockTags.SHULKER_BOXES);
	}
}
