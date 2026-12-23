package wayfarer.client.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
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
	 * can let more come down, as in a cave ceiling of gravel, which floats until a block beside it changes. What stays can get
	 * another shape, such as a fence that was connected to the block.
	 */
	static LevelWith after(Level level, BlockPos pos, BlockState changed) {
		Map<BlockPos, BlockState> changes = new LinkedHashMap<>(Map.of(pos, changed));
		LevelWith after = new LevelWith(level, changes);
		Deque<BlockPos> next = new ArrayDeque<>(changes.keySet());
		while (!next.isEmpty()) {
			BlockPos from = next.remove();
			for (Direction side : Direction.values()) {
				BlockPos at = from.relative(side);
				BlockState now = after.getBlockState(at);
				if (now.isAir() || at.equals(pos) || at.distChessboard(pos) > NEAR) continue;
				BlockState then = goes(level, after, at) ? Blocks.AIR.defaultBlockState()
					: now.updateShape(after, level, at, side.getOpposite(), from, after.getBlockState(from), level.getRandom());
				if (then == now) continue;
				// Its neighbors look again when it goes, and once when only its shape changes, or two could go on forever.
				if (changes.put(at, then) == null || then.isAir()) next.add(at);
			}
		}
		return after;
	}

	/**
	 * Whether a block beside one that changes comes down or off. Vanilla: sand and the like look for a floor whenever any block
	 * beside them changes ({@code FallingBlock.updateShape}), but dripstone comes down only when it loses what it is attached to,
	 * like all that needs a block to hold it. Scaffolding goes by how far its neighbors say they are from a floor, and they count up
	 * together until all of it goes ({@code ScaffoldingBlock.tick}). Cost: a bridge of it with a floor at both ends is taken to come
	 * down as well.
	 */
	private static boolean goes(LevelReader level, LevelWith after, BlockPos at) {
		BlockState state = level.getBlockState(at);
		if (falls(state) && !(state.getBlock() instanceof SpeleothemBlock)) return FallingBlock.isFree(after.getBlockState(at.below()));
		if (state.getBlock() instanceof ScaffoldingBlock) {
			return ScaffoldingBlock.getDistance(after, at) > state.getValue(ScaffoldingBlock.DISTANCE);
		}
		return state.canSurvive(level, at) && !state.canSurvive(after, at);
	}

	/** Whether the block comes down as a whole when nothing holds it, instead of dropping as an item, like dripstone that points up. */
	static boolean falls(BlockState state) {
		return state.getBlock() instanceof Fallable && state.getValueOrElse(SpeleothemBlock.TIP_DIRECTION, Direction.DOWN) == Direction.DOWN;
	}
}
