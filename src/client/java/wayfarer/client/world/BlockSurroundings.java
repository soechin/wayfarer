package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.breaking.NaturalBlocks;

/** Reads from the world what {@link BreakRules} has to know about a block. */
public final class BlockSurroundings {
	private BlockSurroundings() {
	}

	public static BreakRules.Block of(LocalPlayer player, BlockPos pos) {
		Level level = player.level();
		AABB body = player.getBoundingBox();
		boolean inColumn = body.maxX > pos.getX() && body.minX < pos.getX() + 1 && body.maxZ > pos.getZ() && body.minZ < pos.getZ() + 1;
		boolean below = pos.getY() < body.minY;
		return new BreakRules.Block(id(level.getBlockState(pos)), inColumn && below, fluid(level, pos), holds(level, pos),
			inColumn && !below ? falls(level, pos) : null);
	}

	/** Block id without {@code minecraft:}. */
	public static String id(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	/** Such as {@code oak_log at 1,2,3}. */
	public static String name(Level level, BlockPos pos) {
		return id(level.getBlockState(pos)) + " at " + pos.getX() + "," + pos.getY() + "," + pos.getZ();
	}

	private static String fluid(Level level, BlockPos pos) {
		String found = name(level.getFluidState(pos));
		for (Direction side : Direction.values()) {
			if (found == null) found = name(level.getFluidState(pos.relative(side)));
		}
		return found;
	}

	private static String name(FluidState fluid) {
		return fluid.isEmpty() ? null : id(fluid.createLegacyBlock());
	}

	/** The first neighbor that is not natural and would drop or come down without the block, or null. */
	private static String holds(Level level, BlockPos pos) {
		LevelWithout without = new LevelWithout(level, pos);
		for (Direction side : Direction.values()) {
			BlockPos at = pos.relative(side);
			BlockState state = level.getBlockState(at);
			if (state.isAir() || NaturalBlocks.ALL.contains(id(state))) continue;
			boolean restsOnIt = side == Direction.UP && state.getBlock() instanceof Fallable;
			if (restsOnIt || state.canSurvive(level, at) && !state.canSurvive(without, at)) return name(level, at);
		}
		return null;
	}

	/** Something above the block that would come down after it, such as gravel, or that hangs from it, such as dripstone. */
	private static String falls(Level level, BlockPos pos) {
		for (BlockPos at : new BlockPos[] {pos.above(), pos.below()}) {
			if (level.getBlockState(at).getBlock() instanceof Fallable) return name(level, at);
		}
		return null;
	}
}
