package wayfarer.client.road;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.Timber;

import java.util.List;

/** Tells trees from what is built of their logs. Client thread only. */
public final class Trees {
	private Trees() {
	}

	/** Whether these are leaves that have grown, which go when no log is near them. Vanilla: those that a player has placed are persistent. */
	public static boolean areGrownLeaves(BlockState state) {
		return state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT);
	}

	/** What tells whether logs that are connected are trees. */
	public static Timber timber(Level level, List<Pos> logs) {
		return new Timber(logs.stream().anyMatch(log -> hasLeaves(level, BlockSurroundings.at(log))), built(level, logs));
	}

	/** The first thing that may be built and touches one of the logs, or null. */
	private static String built(Level level, List<Pos> logs) {
		for (Pos log : logs) {
			for (Direction side : Direction.values()) {
				BlockPos at = BlockSurroundings.at(log).relative(side);
				BlockState state = level.getBlockState(at);
				if (Timber.mayBeBuilt(BlockSurroundings.id(state), !state.getCollisionShape(level, at).isEmpty())) return BlockSurroundings.name(level, at);
			}
		}
		return null;
	}

	/** Whether leaves have grown on the log, or what grows on a huge fungus instead. */
	private static boolean hasLeaves(Level level, BlockPos log) {
		for (Direction side : Direction.values()) {
			BlockState state = level.getBlockState(log.relative(side));
			if (state.is(BlockTags.WART_BLOCKS) || areGrownLeaves(state)) return true;
		}
		return false;
	}
}
