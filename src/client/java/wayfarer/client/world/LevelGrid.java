package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;

/** The blocks the client knows, as the path finder sees them. Use on the client thread only. */
public final class LevelGrid implements Grid {
	private final Level level;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	/** What was found out about a block state before: a search reads the same few states very often. */
	private final Map<BlockState, Cell> known = new IdentityHashMap<>();
	/** What a block is instead of what {@link Cell#of} says, by its id, or null. */
	private final Function<String, Cell> instead;
	/**
	 * The border that nobody gets through, or null for a player who is beyond it already and can come back. Design choice: a block counts as
	 * beyond it when vanilla lets nobody change it ({@code WorldBorder.isWithinBounds}). Cost: with the border in the middle of a block, that is
	 * one to the west and north where the player could still stand.
	 */
	private final WorldBorder border;
	private final int mostDrop;

	/** Those that the player is in, also when they have just left the world. The game has none any more then, but what they did there is still told. */
	public LevelGrid(LocalPlayer player) {
		this(player, _ -> null);
	}

	private LevelGrid(LocalPlayer player, Function<String, Cell> instead) {
		level = player.level();
		this.instead = instead;
		border = holdsBack(player) ? level.getWorldBorder() : null;
		// Vanilla: no fall hurts a player who may fly (Player.causeFallDamage). None is deeper than the world is high.
		mostDrop = player.getAbilities().mayfly ? level.getHeight() : Body.MAX_DROP;
	}

	/** Whether the border of the world is a wall for the player. Vanilla: only from within ({@code WorldBorder.isInsideCloseToBorder}). */
	private static boolean holdsBack(LocalPlayer player) {
		return player.level().getWorldBorder().isWithinBounds(player.position());
	}

	/** Whether the player cannot get there because it is beyond the border of the world. */
	public static boolean beyondBorder(LocalPlayer player, int x, int z) {
		return holdsBack(player) && !player.level().getWorldBorder().isWithinBounds(x, z);
	}

	/** The same blocks for a player who is in lava. */
	public static LevelGrid inLava(LocalPlayer player) {
		return new LevelGrid(player, Cell::inLava);
	}

	/** The same blocks for a player who is to get into a portal of this kind. */
	public static LevelGrid intoPortal(LocalPlayer player, BlockState portal) {
		String kind = id(portal);
		return new LevelGrid(player, id -> Cell.intoPortal(kind, id));
	}

	private static String id(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	@Override
	public Cell cell(int x, int y, int z) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
		if (chunk == null) return Cell.UNLOADED;
		if (border != null && !border.isWithinBounds(x, z)) return Cell.AVOID;
		pos.set(x, y, z);
		BlockState state = chunk.getBlockState(pos);
		Cell cell = known.get(state);
		if (cell == null) {
			cell = cell(state, pos);
			// The shape of a few blocks, such as an opening shulker box, depends on more than the state.
			if (!state.getBlock().hasDynamicShape()) known.put(state, cell);
		}
		return cell;
	}

	@Override
	public int mostDrop() {
		return mostDrop;
	}

	/** By the head or the neck of an ender dragon that sits. */
	@Override
	public boolean hurts(int x, int y, int z) {
		if (level.dragonParts().isEmpty()) return false;
		double floor = floor(new Pos(x, y, z));
		return DragonSight.touches(level, EntityTypes.PLAYER.getDimensions().makeBoundingBox(x + 0.5, Double.isNaN(floor) ? y : floor, z + 0.5));
	}

	/** What a block would be there. */
	public Cell cell(BlockState state, BlockPos pos) {
		String id = id(state);
		Cell other = instead.apply(id);
		if (other != null) return other;
		VoxelShape shape = state.getCollisionShape(level, pos);
		boolean fluid = !state.getFluidState().isEmpty();
		boolean stairs = state.getBlock() instanceof StairBlock;
		boolean upright = stairs && state.getValue(StairBlock.HALF) == Half.BOTTOM;
		// Upside down, their full half is on top: a floor like that of a full block. Upright, water in them is around the feet on the lower half.
		boolean full = stairs ? !upright || !fluid : state.isCollisionShapeFullBlock(level, pos);
		Cell cell = Cell.of(id, fluid, shape.isEmpty(), full ? 1 : flatTop(shape));
		if (cell.equals(Cell.WATER) && state.getFluidState().isFalling()) return Cell.WATERFALL;
		if (state.getBlock() instanceof DoorBlock && !fluid && !shape.isEmpty()) return doorway(shape, cell);
		return upright && cell.kind() == Cell.Kind.FLOOR ? stairs(state) : cell;
	}

	/** How much of its height the block there fills all over, so that nothing falls past it: 1 for a full block, and 0 for one with gaps, such as a fence. */
	public static double top(Level level, BlockPos pos) {
		return flatTop(level.getBlockState(pos).getCollisionShape(level, pos));
	}

	/** The height of a shape with one box that covers the whole top, otherwise 0: a bed or scaffolding has several there. */
	private static double flatTop(VoxelShape shape) {
		if (shape.isEmpty()) return 0;
		double top = shape.max(Direction.Axis.Y);
		for (AABB box : shape.toAabbs()) {
			if (box.maxY == top && box.minX <= 0 && box.minZ <= 0 && box.maxX >= 1 && box.maxZ >= 1) return top;
		}
		return 0;
	}

	/**
	 * A door is room beside its leaf. Which side that is on follows from the shape, for which vanilla looks at where the door faces, at its hinge
	 * and at whether it is open ({@code DoorBlock.getShape}).
	 *
	 * @param other what a door of another mod is whose shape is no such leaf
	 */
	private static Cell doorway(VoxelShape shape, Cell other) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
			double thick = positive ? 1 - shape.min(side.getAxis()) : shape.max(side.getAxis());
			if (thick <= Cell.LEAF) return Cell.doorway(side.getStepX(), side.getStepZ());
		}
		return other;
	}

	/** Stairs go up toward the side they face, except that at an inner corner every side has a high half. */
	private static Cell stairs(BlockState state) {
		StairsShape shape = state.getValue(StairBlock.SHAPE);
		if (shape == StairsShape.INNER_LEFT || shape == StairsShape.INNER_RIGHT) return Cell.stairs(0, 0);
		Direction low = state.getValue(StairBlock.FACING).getOpposite();
		return Cell.stairs(low.getStepX(), low.getStepZ());
	}
}
