package wayfarer.client.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;

/** Finds out what goes with a block that changes: what comes down after it, such as sand, and what comes off it, such as a torch. */
final class Collapse {
	/**
	 * Derived: this is looked for so many blocks around the one that changes. A block that can be reached is at most 5 blocks
	 * from the eyes to a side (vanilla {@code Attributes.BLOCK_INTERACTION_RANGE}: 4.5, in creative mode 0.5 more), so everything
	 * over the body is nearer than this. Cost: what would start to fall farther away is not seen, such as lava on top of a column
	 * of gravel higher than this.
	 */
	private static final int NEAR = 6;

	private Collapse() {
	}

	/**
	 * The world once the block at {@code pos} is {@code changed} and all that goes with it is gone, nearest first. Each of these
	 * can let more come down, as in a cave ceiling of gravel, which floats until a block beside it changes.
	 */
	static LevelWith after(LevelReader level, BlockPos pos, BlockState changed) {
		Map<BlockPos, BlockState> changes = new LinkedHashMap<>(Map.of(pos, changed));
		LevelWith after = new LevelWith(level, changes);
		Deque<BlockPos> next = new ArrayDeque<>(changes.keySet());
		while (!next.isEmpty()) {
			BlockPos from = next.remove();
			for (Direction side : Direction.values()) {
				BlockPos at = from.relative(side);
				if (at.distChessboard(pos) <= NEAR && !changes.containsKey(at) && goes(level, after, at)) {
					changes.put(at, Blocks.AIR.defaultBlockState());
					next.add(at);
				}
			}
		}
		return after;
	}

	/**
	 * Whether a block beside one that changes comes down or off. Vanilla: sand and the like look for a floor whenever any block
	 * beside them changes ({@code FallingBlock.updateShape}), but dripstone comes down only when it loses what it is attached to,
	 * like all that needs a block to hold it.
	 */
	private static boolean goes(LevelReader level, LevelWith after, BlockPos at) {
		BlockState state = level.getBlockState(at);
		if (falls(state) && !(state.getBlock() instanceof SpeleothemBlock)) return FallingBlock.isFree(after.getBlockState(at.below()));
		return state.canSurvive(level, at) && !state.canSurvive(after, at);
	}

	/** Whether the block comes down as a whole when nothing holds it, instead of dropping as an item. */
	static boolean falls(BlockState state) {
		return state.getBlock() instanceof Fallable;
	}
}
