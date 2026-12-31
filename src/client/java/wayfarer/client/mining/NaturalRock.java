package wayfarer.client.mining;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import wayfarer.client.breaking.Tools;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.breaking.ToolWish;
import wayfarer.core.mining.Rock;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** The blocks that the client knows, for one who digs for one kind of ground or rock. One for each look at the world. Client thread only. */
final class NaturalRock implements Rock {
	private final LocalPlayer player;
	private final Level level;
	private final Grid grid;
	private final Set<Block> kinds;
	private final Predicate<Pos> kept;
	/** What was found out about a place before: many tunnels lead through the same ones. */
	private final Map<Pos, Spot> known = new HashMap<>();
	/** Whether a block would drop something, by its state: to look through all that the player carries takes long. */
	private final Map<BlockState, Boolean> drops = new IdentityHashMap<>();

	/**
	 * @param kinds the blocks to get
	 * @param kept  the places where nothing is dug, whatever is there
	 */
	NaturalRock(LocalPlayer player, Grid grid, Set<Block> kinds, Predicate<Pos> kept) {
		this.player = player;
		this.grid = grid;
		this.kinds = kinds;
		this.kept = kept;
		level = player.level();
	}

	/** Whether the player may dig a block that is in the way: a natural one, and none that would be lost with such a tool, or wear it out. */
	static boolean mayDig(LocalPlayer player, BlockState state, ToolWish wish) {
		return NaturalDigging.isNatural(state) && Tools.outcome(player, state, player.blockPosition(), wish) == ToolChoice.Outcome.DROPS;
	}

	@Override
	public Spot spot(Pos pos) {
		Spot spot = known.get(pos);
		if (spot == null) {
			spot = look(pos);
			known.put(pos, spot);
		}
		return spot;
	}

	@Override
	public boolean isKind(Pos pos) {
		return kinds.contains(level.getBlockState(BlockSurroundings.at(pos)).getBlock());
	}

	@Override
	public boolean isFloor(Pos pos) {
		return grid.cell(pos).isFloor();
	}

	@Override
	public boolean isCaveFloor(Pos pos) {
		Pos above = pos.up(1);
		return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.x(), pos.z()) > above.y() && grid.standable(above);
	}

	private Spot look(Pos pos) {
		BlockPos at = BlockSurroundings.at(pos);
		BlockState state = level.getBlockState(at);
		Cell.Kind cell = grid.cell(pos).kind();
		if (cell == Cell.Kind.OPEN && (state.isAir() || isTorch(state) || NaturalDigging.isNatural(state))) return Spot.FREE;
		boolean wanted = kinds.contains(state.getBlock());
		boolean may = cell != Cell.Kind.UNLOADED && !kept.test(pos) && !BlockSurroundings.outside(level, at) && state.getFluidState().isEmpty()
			&& (wanted || drops.computeIfAbsent(state, block -> mayDig(player, block, ToolWish.ANY)))
			&& isFreeOfOthers(at) && NaturalDigging.carries(player, at, NaturalDigging::isNatural) == null;
		if (!may) return Spot.KEPT;
		return wanted ? Spot.WANTED : Spot.OTHER;
	}

	/** Whether the block has neither water or lava beside it nor anything that may be built. The torches that the player puts up in a tunnel do not count. */
	private boolean isFreeOfOthers(BlockPos at) {
		for (Direction side : Direction.values()) {
			BlockState beside = level.getBlockState(at.relative(side));
			if (!beside.getFluidState().isEmpty() || !beside.isAir() && !isTorch(beside) && !NaturalDigging.isNatural(beside)) return false;
		}
		return true;
	}

	private static boolean isTorch(BlockState state) {
		return state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH);
	}
}
