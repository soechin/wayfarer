package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.breaking.NaturalBlocks;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;

/** Reads from the world what {@link BreakRules} has to know about a block. */
public final class BlockSurroundings {
	private BlockSurroundings() {
	}

	public static BreakRules.Block of(LocalPlayer player, BlockPos pos) {
		Level level = player.level();
		AABB body = player.getBoundingBox();
		BlockState state = level.getBlockState(pos);
		boolean buries = state.isSuffocating(level, pos) && body.intersects(new AABB(pos));
		Set<BlockPos> gone = gone(level, pos);
		return new BreakRules.Block(id(state), inColumn(body, pos) && pos.getY() < body.minY, buries, fluid(level, pos, gone),
			holds(level, gone), falls(level, body, pos, gone));
	}

	/** Whether some part of the body is right above the block, right below it, or in it. */
	private static boolean inColumn(AABB body, BlockPos pos) {
		return body.maxX > pos.getX() && body.minX < pos.getX() + 1 && body.maxZ > pos.getZ() && body.minZ < pos.getZ() + 1;
	}

	/** Block id without {@code minecraft:}. One of another mod keeps its namespace, so it is never taken for a vanilla block. */
	public static String id(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toShortString();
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

	/**
	 * The block itself and the natural ones that come down after it, such as sand: they leave their places too. Each of them
	 * can let more come down, as in a cave ceiling of gravel, which floats until a block beside it changes.
	 */
	private static Set<BlockPos> gone(Level level, BlockPos pos) {
		Set<BlockPos> gone = new LinkedHashSet<>(Set.of(pos));
		LevelWithout without = new LevelWithout(level, gone);
		Deque<BlockPos> next = new ArrayDeque<>(gone);
		while (!next.isEmpty()) {
			BlockPos from = next.remove();
			for (Direction side : Direction.values()) {
				BlockPos at = from.relative(side);
				BlockState state = level.getBlockState(at);
				if (state.getBlock() instanceof Fallable && natural(state) && letsGo(level, without, at) && gone.add(at)) next.add(at);
			}
		}
		return gone;
	}

	/**
	 * Whether a block beside the places that become empty drops or comes down. Vanilla: sand and the like look for a floor
	 * whenever any block beside them changes ({@code FallingBlock.updateShape}); everything else, dripstone included, only
	 * when it loses what it is attached to.
	 */
	private static boolean letsGo(Level level, LevelWithout without, BlockPos at) {
		BlockState state = level.getBlockState(at);
		if (state.getBlock() instanceof Fallable && !(state.getBlock() instanceof SpeleothemBlock)) {
			return FallingBlock.isFree(without.getBlockState(at.below()));
		}
		return state.canSurvive(level, at) && !state.canSurvive(without, at);
	}

	private static boolean natural(BlockState state) {
		return NaturalBlocks.ALL.contains(id(state));
	}

	/** Water or lava in or beside one of the places that become empty, or null. */
	private static String fluid(Level level, BlockPos broken, Set<BlockPos> gone) {
		for (BlockPos pos : gone) {
			String found = name(level.getFluidState(pos));
			for (Direction side : Direction.values()) {
				if (found == null) found = name(level.getFluidState(pos.relative(side)));
			}
			if (found != null) return found + " in or beside " + (pos.equals(broken) ? "it" : name(level, pos));
		}
		return null;
	}

	private static String name(FluidState fluid) {
		return fluid.isEmpty() ? null : id(fluid.createLegacyBlock());
	}

	/** The first block beside the places that become empty that is not natural and would drop or come down, or null. */
	private static String holds(Level level, Set<BlockPos> gone) {
		LevelWithout without = new LevelWithout(level, gone);
		for (BlockPos pos : gone) {
			for (Direction side : Direction.values()) {
				BlockPos at = pos.relative(side);
				BlockState state = level.getBlockState(at);
				if (!state.isAir() && !natural(state) && letsGo(level, without, at)) return name(level, at);
			}
		}
		return null;
	}

	/** The first block above the body that comes down after the broken one, or null. */
	private static String falls(Level level, AABB body, BlockPos broken, Set<BlockPos> gone) {
		for (BlockPos pos : gone) {
			if (!pos.equals(broken) && inColumn(body, pos) && pos.getY() >= body.minY) return name(level, pos);
		}
		return null;
	}
}
