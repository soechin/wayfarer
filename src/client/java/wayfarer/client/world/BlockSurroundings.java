package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.observe.Coords;
import wayfarer.core.placing.PlaceRules;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** Reads from the world what the rules for breaking and placing have to know about a block. */
public final class BlockSurroundings {
	/**
	 * Derived: what comes down is looked for this many blocks around the one that changes. A block that can be reached is at most
	 * 5 blocks from the eyes to a side (vanilla {@code Attributes.BLOCK_INTERACTION_RANGE}: 4.5, in creative mode 0.5 more), so
	 * everything over the body is nearer than this. Cost: what would start to fall farther away is not seen, such as lava on top
	 * of a column of gravel higher than this.
	 */
	private static final int NEAR = 6;

	private BlockSurroundings() {
	}

	public static BreakRules.Block of(LocalPlayer player, BlockPos pos) {
		Level level = player.level();
		AABB body = player.getBoundingBox();
		BlockState state = level.getBlockState(pos);
		boolean buries = state.isSuffocating(level, pos) && body.intersects(new AABB(pos));
		return new BreakRules.Block(inColumn(body, pos) && pos.getY() < body.minY, buries, fluid(level, pos),
			falls(level, body, pos, Blocks.AIR.defaultBlockState()));
	}

	/**
	 * What the rules have to know about the place at {@code pos}.
	 *
	 * @param block  id of the block to place
	 * @param taken  whether vanilla does not replace what is there
	 * @param placed the block as vanilla would put it there, or null if it would not
	 */
	public static PlaceRules.Place place(LocalPlayer player, BlockPos pos, String block, boolean taken, BlockState placed) {
		Level level = player.level();
		AABB body = player.getBoundingBox();
		AABB space = new AABB(pos);
		return new PlaceRules.Place(block, taken ? id(level.getBlockState(pos)) : null,
			level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos), placed != null, body.intersects(space),
			!level.getEntities(player, space, entity -> entity.blocksBuilding).isEmpty(),
			placed == null ? null : fallsWhenPlaced(level, body, pos, placed));
	}

	/** What would come down on the body, which can be the block itself, or null. */
	private static String fallsWhenPlaced(Level level, AABB body, BlockPos pos, BlockState placed) {
		if (comesDown(level, pos, placed) && inColumn(body, pos) && pos.getY() >= body.minY) return id(placed);
		return falls(level, body, pos, placed);
	}

	/** Whether {@code placed} would not stay at {@code pos}, as sand without a block below. */
	public static boolean comesDown(Level level, BlockPos pos, BlockState placed) {
		return placed.getBlock() instanceof Fallable && !(placed.getBlock() instanceof SpeleothemBlock)
			&& FallingBlock.isFree(level.getBlockState(pos.below()));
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
		return id(level.getBlockState(pos)) + " at " + text(pos);
	}

	/** As positions are written in replies. */
	public static String text(BlockPos pos) {
		return Coords.block(pos.getX(), pos.getY(), pos.getZ());
	}

	/** Whether there is only air, water or lava: the crosshair goes through them. */
	public static boolean nothing(Level level, BlockPos pos) {
		return level.getBlockState(pos).getShape(level, pos).isEmpty();
	}

	/**
	 * Looks at the block at {@code pos}, which changes, and at those near it that come down after it, such as sand, nearest
	 * first. Each of them can let more come down, as in a cave ceiling of gravel, which floats until a block beside it changes.
	 *
	 * @param danger what is bad about such a place, or null
	 * @return the first danger, or null; nothing more is looked at once there is one
	 */
	private static String firstDanger(Level level, BlockPos pos, BlockState changed, Function<BlockPos, String> danger) {
		Map<BlockPos, BlockState> changes = new HashMap<>(Map.of(pos, changed));
		LevelWith after = new LevelWith(level, changes);
		Deque<BlockPos> next = new ArrayDeque<>(changes.keySet());
		while (!next.isEmpty()) {
			BlockPos from = next.remove();
			String found = danger.apply(from);
			if (found != null) return found;
			for (Direction side : Direction.values()) {
				BlockPos at = from.relative(side);
				BlockState state = level.getBlockState(at);
				if (state.getBlock() instanceof Fallable && at.distChessboard(pos) <= NEAR && !changes.containsKey(at)
					&& letsGo(level, after, at, state)) {
					changes.put(at, Blocks.AIR.defaultBlockState());
					next.add(at);
				}
			}
		}
		return null;
	}

	/**
	 * Whether a block that can fall, beside one that changes, comes down. Vanilla: sand and the like look for a
	 * floor whenever any block beside them changes ({@code FallingBlock.updateShape}), but dripstone comes down only when it
	 * loses what it is attached to.
	 */
	private static boolean letsGo(Level level, LevelWith after, BlockPos at, BlockState state) {
		if (state.getBlock() instanceof SpeleothemBlock) return state.canSurvive(level, at) && !state.canSurvive(after, at);
		return FallingBlock.isFree(after.getBlockState(at.below()));
	}

	/** Water or lava in or beside one of the places that become empty when the block breaks, or null. */
	private static String fluid(Level level, BlockPos broken) {
		return firstDanger(level, broken, Blocks.AIR.defaultBlockState(), pos -> {
			String found = name(level.getFluidState(pos));
			for (Direction side : Direction.values()) {
				if (found == null) found = name(level.getFluidState(pos.relative(side)));
			}
			return found == null ? null : found + " in or beside " + (pos.equals(broken) ? "it" : name(level, pos));
		});
	}

	private static String name(FluidState fluid) {
		return fluid.isEmpty() ? null : id(fluid.createLegacyBlock());
	}

	/** The first block above the body that comes down when the one at {@code at} changes, or null. */
	private static String falls(Level level, AABB body, BlockPos at, BlockState changed) {
		return firstDanger(level, at, changed,
			pos -> !pos.equals(at) && inColumn(body, pos) && pos.getY() >= body.minY ? name(level, pos) : null);
	}
}
