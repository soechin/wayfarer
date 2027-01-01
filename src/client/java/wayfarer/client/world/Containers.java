package wayfarer.client.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.Set;
import java.util.stream.Stream;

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

	/** The position of the other half of a large chest, or null. */
	public static BlockPos otherHalf(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE ? ChestBlock.getConnectedBlockPos(pos, state) : null;
	}

	/**
	 * The ways in which a chest becomes one half of a large one with a single chest of the same kind that is beside {@code pos}. Vanilla: that one faces the same way and is to its
	 * left or right. When the player sneaks, only a click on the side of that one does it ({@code ChestBlock.getStateForPlacement}).
	 *
	 * @param alone the block as it comes there otherwise; there is no such way when it is no single chest
	 */
	public static Stream<BlockState> halves(Level level, BlockPos pos, BlockState alone) {
		if (!isSingle(alone)) return Stream.empty();
		return Direction.Plane.HORIZONTAL.stream().flatMap(facing -> Stream.of(ChestType.LEFT, ChestType.RIGHT)
			.map(type -> alone.setValue(ChestBlock.FACING, facing).setValue(ChestBlock.TYPE, type))).filter(half -> {
				BlockState other = level.getBlockState(ChestBlock.getConnectedBlockPos(pos, half));
				return other.is(half.getBlock()) && isSingle(other) && other.getValue(ChestBlock.FACING) == half.getValue(ChestBlock.FACING);
			});
	}

	private static boolean isSingle(BlockState state) {
		return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) == ChestType.SINGLE;
	}
}
