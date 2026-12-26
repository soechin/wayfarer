package wayfarer.client.road;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Tells trees from what is built of their logs. Client thread only. */
public final class Trees {
	private Trees() {
	}

	/** Whether leaves have grown on the log, or what grows on a huge fungus instead. Vanilla: leaves that a player has placed are persistent. */
	public static boolean hasLeaves(Level level, BlockPos log) {
		for (Direction side : Direction.values()) {
			BlockState state = level.getBlockState(log.relative(side));
			if (state.is(BlockTags.WART_BLOCKS) || state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT)) return true;
		}
		return false;
	}
}
