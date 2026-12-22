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

import java.util.ArrayList;
import java.util.List;

/** Reads from the world what {@link BreakRules} has to know about a block. */
public final class BlockSurroundings {
	private BlockSurroundings() {
	}

	public static BreakRules.Block of(LocalPlayer player, BlockPos pos) {
		Level level = player.level();
		AABB body = player.getBoundingBox();
		boolean inColumn = body.maxX > pos.getX() && body.minX < pos.getX() + 1 && body.maxZ > pos.getZ() && body.minZ < pos.getZ() + 1;
		boolean below = pos.getY() < body.minY;
		List<BlockPos> gone = gone(level, pos);
		return new BreakRules.Block(id(level.getBlockState(pos)), inColumn && below, fluid(level, gone), holds(level, gone),
			inColumn && !below ? falls(level, pos) : null);
	}

	/** Block id without {@code minecraft:}. */
	public static String id(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	/**
	 * Id of the block that holds the player up: a slab the feet are in, or at an edge the block beside them. When nothing does,
	 * the block at the bottom of the feet, such as air or water.
	 */
	public static String under(LocalPlayer player) {
		return id(player.level().getBlockState(player.getOnPos()));
	}

	/** Such as {@code oak_log at 1,2,3}. */
	public static String name(Level level, BlockPos pos) {
		return id(level.getBlockState(pos)) + " at " + pos.getX() + "," + pos.getY() + "," + pos.getZ();
	}

	/** The block itself, first, and the natural ones on top of it that come down after it, such as sand: they leave their places too. */
	private static List<BlockPos> gone(Level level, BlockPos pos) {
		List<BlockPos> gone = new ArrayList<>(List.of(pos));
		BlockPos at = pos.above();
		while (level.getBlockState(at).getBlock() instanceof Fallable && natural(level.getBlockState(at))) {
			gone.add(at);
			at = at.above();
		}
		return gone;
	}

	private static boolean natural(BlockState state) {
		return NaturalBlocks.ALL.contains(id(state));
	}

	/** Water or lava in or beside one of the places that become empty, or null. */
	private static String fluid(Level level, List<BlockPos> gone) {
		for (BlockPos pos : gone) {
			String found = name(level.getFluidState(pos));
			for (Direction side : Direction.values()) {
				if (found == null) found = name(level.getFluidState(pos.relative(side)));
			}
			if (found != null) return found + " in or beside " + (pos.equals(gone.getFirst()) ? "it" : name(level, pos));
		}
		return null;
	}

	private static String name(FluidState fluid) {
		return fluid.isEmpty() ? null : id(fluid.createLegacyBlock());
	}

	/** The first block beside the places that become empty that is not natural and would drop or come down, or null. */
	private static String holds(Level level, List<BlockPos> gone) {
		LevelWithout without = new LevelWithout(level, gone);
		for (BlockPos pos : gone) {
			for (Direction side : Direction.values()) {
				BlockPos at = pos.relative(side);
				BlockState state = level.getBlockState(at);
				if (state.isAir() || natural(state)) continue;
				boolean restsOnIt = side == Direction.UP && state.getBlock() instanceof Fallable;
				if (restsOnIt || state.canSurvive(level, at) && !state.canSurvive(without, at)) return name(level, at);
			}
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
