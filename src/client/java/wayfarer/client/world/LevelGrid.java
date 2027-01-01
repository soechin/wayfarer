package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.PotentSulfurBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.PotentSulfurState;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Fumes;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** The blocks the client knows, as the path finder sees them. Use on the client thread only. */
public final class LevelGrid implements Grid {
	/**
	 * Design choice: no step that burns the player with 3 hearts or less, because it takes half a one each time, and a mob or a fall may come on top. Cost: with so
	 * little health there is no way down from such a floor, but still one across it and up.
	 */
	private static final float SPARE_HEALTH = 6;
	/** The kinds of blocks that are something else for a player who is in them, see {@link Grid#leaving}, or who opens them. */
	private static final Set<Cell.Kind> UNSTEADY = EnumSet.of(Cell.Kind.DOORWAY, Cell.Kind.PORTAL, Cell.Kind.HARMFUL, Cell.Kind.FIRE, Cell.Kind.COBWEB);
	/** Vanilla: potent sulfur that throws up whoever is above it, now and then or all the time ({@code PotentSulfurBlock.getTicker}). */
	private static final Set<PotentSulfurState> GEYSERS = EnumSet.of(PotentSulfurState.DORMANT, PotentSulfurState.ERUPTING, PotentSulfurState.CONTINUOUS);

	private final LocalPlayer player;
	private final Level level;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	/** What was found out about a block state before: a search reads the same few states very often. */
	private final Map<BlockState, Cell> known = new IdentityHashMap<>();
	/** What a block is instead of what {@link Cell#of} says, by its id, or null. */
	private final Function<String, Cell> instead;
	/** Whether what the player can climb is something to climb, rather than what it is for somebody who only walks. */
	private final boolean climbs;
	/**
	 * The border that nobody gets through, or null for a player who is beyond it already and can come back. Design choice: a block counts as
	 * beyond it when vanilla lets nobody change it ({@code WorldBorder.isWithinBounds}). Cost: with the border in the middle of a block, that is
	 * one to the west and north where the player could still stand.
	 */
	private final WorldBorder border;
	private final List<Double> bounds;
	private final int mostDrop;
	/** What {@link #sparesHealth} was at first. */
	private final boolean sparedHealth;
	/**
	 * Where what is there can become something else for the player although the block stays the same: a door by what hangs on it, what hurts or holds only who is not
	 * in it already, water by what is below it, and a shape that depends on more than the state.
	 */
	private final Set<Pos> unsteady = new HashSet<>();
	/** Whether an ender dragon or its breath was around when somebody looked. */
	private boolean nearDragon;
	/** Where dragon's breath was in the game tick {@link #breathTick}, or null before the first look. */
	private Fumes breath;
	private int breathTick;

	/** Those that the player is in, also when they have just left the world. The game has none any more then, but what they did there is still told. */
	public LevelGrid(LocalPlayer player) {
		this(player, _ -> null, false);
	}

	private LevelGrid(LocalPlayer player, Function<String, Cell> instead, boolean climbs) {
		this.player = player;
		level = player.level();
		this.instead = instead;
		this.climbs = climbs;
		border = holdsBack(player) ? level.getWorldBorder() : null;
		bounds = border == null ? List.of() : List.of(border.getMinX(), border.getMinZ(), border.getMaxX(), border.getMaxZ());
		// Vanilla: no fall hurts a player who may fly (Player.causeFallDamage). None is deeper than the world is high.
		mostDrop = player.getAbilities().mayfly ? level.getHeight() : Body.MAX_DROP;
		sparedHealth = sparesHealth();
	}

	/** Whether the border of the world is a wall for the player. Vanilla: only from within ({@code WorldBorder.isInsideCloseToBorder}). */
	private static boolean holdsBack(LocalPlayer player) {
		return player.level().getWorldBorder().isWithinBounds(player.position());
	}

	/** Whether the player cannot get there because it is beyond the border of the world. */
	public static boolean beyondBorder(LocalPlayer player, int x, int z) {
		return holdsBack(player) && !player.level().getWorldBorder().isWithinBounds(x, z);
	}

	/** The same blocks for a player who sneaks over floors that burn. */
	public static LevelGrid sneaking(LocalPlayer player) {
		return new LevelGrid(player, Cell::sneaking, false);
	}

	/** The same for one who also climbs, and puts out the fires that are in the way where they may. */
	public static LevelGrid climbing(LocalPlayer player) {
		return new LevelGrid(player, player.mayBuild() ? Cell::puttingOut : Cell::sneaking, true);
	}

	/** The same for one who digs, and so puts out the fires that are in the way. */
	public static LevelGrid digging(LocalPlayer player) {
		return new LevelGrid(player, Cell::puttingOut, false);
	}

	/** The same blocks for a player who is in lava. */
	public static LevelGrid inLava(LocalPlayer player) {
		return new LevelGrid(player, Cell::inLava, false);
	}

	/** The same blocks for a player who is to get into a portal of this kind. */
	public static LevelGrid intoPortal(LocalPlayer player, BlockState portal) {
		String kind = id(portal);
		return new LevelGrid(player, id -> Cell.intoPortal(kind, id), false);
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
		// The shape of a few blocks, such as an opening shulker box, depends on more than the state.
		boolean moves = state.getBlock().hasDynamicShape();
		Cell cell = known.get(state);
		if (cell == null) {
			cell = cell(state, pos);
			// So does whether an open trapdoor is climbed.
			if (!moves && !(climbs && isOpenTrapdoor(state))) known.put(state, cell);
		}
		BlockState sulfur = cell.equals(Cell.WATER) ? sulfurBelow(chunk, x, y, z) : null;
		if (moves || sulfur != null || UNSTEADY.contains(cell.kind())) unsteady.add(new Pos(x, y, z));
		return sulfur != null && GEYSERS.contains(sulfur.getValue(PotentSulfurBlock.STATE)) ? Cell.BUBBLES : cell;
	}

	/**
	 * The potent sulfur below water, or null when there is none so near that it can throw up who is in that water. Design choice: how deep the water is above that is
	 * not looked at, although vanilla throws nobody up when it is deeper ({@code PotentSulfurBlockEntity.findNoxiousGasSourceBlock}). Cost: the lowest blocks of
	 * deep water are avoided for nothing, but not its surface.
	 */
	private BlockState sulfurBelow(LevelChunk chunk, int x, int y, int z) {
		for (int down = 1; down <= PotentSulfurBlock.ALLOWED_WATER_BLOCKS_ABOVE; down++) {
			BlockState below = chunk.getBlockState(pos.set(x, y - down, z));
			if (below.is(Blocks.POTENT_SULFUR)) return below;
			if (!below.getFluidState().isSourceOfType(Fluids.WATER)) return null;
		}
		return null;
	}

	/** Where somebody has looked at a block that can become something else for the player although it stays the same. */
	public Set<Pos> unsteady() {
		return unsteady;
	}

	/** Whether nothing but blocks can be others than {@code before} saw them, so that whoever remembers that world has to look only at these. Not near an ender dragon. */
	public boolean differsOnlyInBlocks(LevelGrid before) {
		return level == before.level && mostDrop == before.mostDrop && sparedHealth == before.sparedHealth && bounds.equals(before.bounds) && !before.nearDragon && breath() == Fumes.NONE && !nearDragon;
	}

	@Override
	public int mostDrop() {
		return mostDrop;
	}

	@Override
	public boolean sparesHealth() {
		return Health.left(player) > SPARE_HEALTH;
	}

	/** By the head or the neck of an ender dragon that sits. */
	@Override
	public boolean hurts(int x, int y, int z) {
		if (level.dragonParts().isEmpty()) return false;
		double floor = floor(new Pos(x, y, z));
		return DragonSight.touches(level, EntityTypes.PLAYER.getDimensions().makeBoundingBox(x + 0.5, Double.isNaN(floor) ? y : floor, z + 0.5));
	}

	/** Clouds come and grow while the player walks, so it looks again in each game tick. */
	@Override
	public Fumes breath() {
		if (breath == null || breathTick != player.tickCount) {
			breath = Breath.around(player, PathFinder.MAX_DISTANCE).fumes(player, this);
			breathTick = player.tickCount;
			nearDragon |= breath != Fumes.NONE || !level.dragonParts().isEmpty();
		}
		return breath;
	}

	/** What a block would be there. */
	public Cell cell(BlockState state, BlockPos pos) {
		String id = id(state);
		Cell other = instead.apply(id);
		if (other != null) return other;
		Cell climbed = climbs ? climbed(state, pos) : null;
		if (climbed != null) return climbed;
		VoxelShape shape = state.getCollisionShape(level, pos);
		boolean fluid = !state.getFluidState().isEmpty();
		boolean stairs = state.getBlock() instanceof StairBlock;
		boolean upright = stairs && state.getValue(StairBlock.HALF) == Half.BOTTOM;
		// Upside down, their full half is on top: a floor like that of a full block. Upright, water in them is around the feet on the lower half.
		boolean full = stairs ? !upright || !fluid : state.isCollisionShapeFullBlock(level, pos);
		Cell cell = Cell.of(id, fluid, shape.isEmpty(), full ? 1 : flatTop(shape));
		if (cell.equals(Cell.WATER) && state.getFluidState().isFalling()) return Cell.WATERFALL;
		if (state.getBlock() instanceof DoorBlock && !fluid && !shape.isEmpty()) return doorway(shape, cell);
		if (state.getBlock() instanceof FenceGateBlock && cell.equals(Cell.AVOID)) {
			Direction front = state.getValue(FenceGateBlock.FACING);
			return Cell.gate(front.getStepX(), front.getStepZ());
		}
		if (cell.kind() != Cell.Kind.FLOOR) return cell;
		if (state.getBlock() instanceof TrapDoorBlock) {
			// Vanilla: open, it stands on the side that it does not face (TrapDoorBlock.SHAPES), and it turns around that one.
			Direction hinge = state.getValue(TrapDoorBlock.FACING).getOpposite();
			return Cell.trapdoor(cell.top(), hinge.getStepX(), hinge.getStepZ());
		}
		return upright ? stairs(state) : cell;
	}

	/**
	 * What a block is for a player who climbs, or null when there is nothing to climb. Vanilla: whoever is in an open trapdoor climbs as well, when a ladder that faces
	 * the same way is right below it ({@code LivingEntity.trapdoorUsableAsLadder}). In water they swim, along a ladder as anywhere else.
	 */
	private Cell climbed(BlockState state, BlockPos pos) {
		boolean goesOn = isOpenTrapdoor(state) && isLadderBelow(state, pos);
		if (!goesOn && !state.is(BlockTags.CLIMBABLE)) return null;
		if (!state.getFluidState().isEmpty()) return Cell.WATER;
		if (state.getBlock() instanceof ScaffoldingBlock) {
			// Vanilla: only then it has a bottom (ScaffoldingBlock.getCollisionShape).
			return state.getValue(ScaffoldingBlock.BOTTOM) && state.getValue(ScaffoldingBlock.DISTANCE) != 0 ? Cell.PLATFORM : Cell.SCAFFOLDING;
		}
		VoxelShape shape = state.getCollisionShape(level, pos);
		if (shape.isEmpty()) return Cell.climbable(0, 0);
		Direction side = leaf(shape);
		return side == null ? null : Cell.climbable(side.getStepX(), side.getStepZ());
	}

	private static boolean isOpenTrapdoor(BlockState state) {
		return state.getBlock() instanceof TrapDoorBlock && state.getValue(TrapDoorBlock.OPEN);
	}

	private boolean isLadderBelow(BlockState trapdoor, BlockPos pos) {
		BlockState below = level.getBlockState(pos.below());
		return below.is(Blocks.LADDER) && below.getValue(LadderBlock.FACING) == trapdoor.getValue(TrapDoorBlock.FACING);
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
		Direction side = leaf(shape);
		return side == null ? other : Cell.doorway(side.getStepX(), side.getStepZ());
	}

	/** The side of the block on which that shape is, when it is no thicker than the leaf of a door, or null. */
	private static Direction leaf(VoxelShape shape) {
		return Direction.Plane.HORIZONTAL.stream().filter(side -> {
			boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
			return (positive ? 1 - shape.min(side.getAxis()) : shape.max(side.getAxis())) <= Cell.LEAF;
		}).findFirst().orElse(null);
	}

	/** Stairs go up toward the side they face, except that at an inner corner every side has a high half. */
	private static Cell stairs(BlockState state) {
		StairsShape shape = state.getValue(StairBlock.SHAPE);
		if (shape == StairsShape.INNER_LEFT || shape == StairsShape.INNER_RIGHT) return Cell.stairs(0, 0);
		Direction low = state.getValue(StairBlock.FACING).getOpposite();
		return Cell.stairs(low.getStepX(), low.getStepZ());
	}
}
