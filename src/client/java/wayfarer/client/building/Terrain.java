package wayfarer.client.building;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Tools;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.building.BlockLines;
import wayfarer.core.building.LevelArea;
import wayfarer.core.building.LevelRules;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;
import wayfarer.core.road.NaturalBlocks;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The ground of an area in the world: what is still to be dug and filled there, and what stays. Client thread only. */
final class Terrain extends Plot {
	/**
	 * What there is to do at the moment.
	 *
	 * @param dig  blocks to dig
	 * @param fill places of the floor that need a block
	 * @param stay what is not as it should be, and stays so
	 */
	record Todo(Set<Pos> dig, List<Pos> fill, List<BlockLines.Block> stay) {
		int size() {
			return dig.size() + fill.size();
		}
	}

	private final LevelArea area;
	private final GrownTrees trees;
	private final LevelGrid grid;

	Terrain(LocalPlayer player, LevelArea area, GrownTrees trees) {
		super(player);
		this.area = area;
		this.trees = trees;
		grid = new LevelGrid(Minecraft.getInstance().level);
	}

	@Override
	Box box() {
		return area.all();
	}

	@Override
	Cell cell(Pos place) {
		return area.frees(place) ? Cell.OPEN : Cell.SOLID;
	}

	/** Looks at all of it. What is known of a kind of block holds for one look, because the tools change. */
	Todo look() {
		Todo todo = new Todo(new LinkedHashSet<>(), new ArrayList<>(), new ArrayList<>());
		Map<BlockState, LevelRules.Kind> kinds = new IdentityHashMap<>();
		Box all = area.all();
		// From the top down, because what is built holds what carries it.
		for (BlockPos column : BlockPos.betweenClosed(all.x1(), all.y1(), all.z1(), all.x2(), all.y1(), all.z2())) {
			String onTop = null;
			for (int y = all.y2(); y >= all.y1(); y--) onTop = look(column.atY(y), onTop, kinds, todo);
		}
		return todo;
	}

	/** The same for one place; answers what may be built and stands on top of the next one below, or null. */
	private String look(BlockPos at, String onTop, Map<BlockState, LevelRules.Kind> kinds, Todo todo) {
		LevelRules.Kind kind = kinds.computeIfAbsent(player.level().getBlockState(at), state -> kind(state, at));
		boolean floor = at.getY() == area.floor().y1();
		if (!floor && kind.isNothing()) return null;
		Pos pos = BlockSurroundings.pos(at);
		LevelRules.Around around = new LevelRules.Around(!NaturalBlocks.LOGS.contains(kind.id()) || trees.isGrown(player.level(), pos), beside(at), onTop);
		LevelRules.Plan plan = floor ? LevelRules.floor(kind, around) : LevelRules.above(kind, around, at.getY() == area.free().y1());
		switch (plan.work()) {
			case NONE -> {
			}
			case DIG -> todo.dig().add(pos);
			case FILL -> todo.fill().add(pos);
			case STAY -> todo.stay().add(new BlockLines.Block(pos, kind.id(), plan.why()));
		}
		return LevelRules.onTop(kind, around);
	}

	private LevelRules.Kind kind(BlockState state, BlockPos at) {
		boolean natural = NaturalDigging.isNatural(state);
		boolean holds = grid.cell(state, at).isFloor() && !isLeaves(state);
		return new LevelRules.Kind(BlockSurroundings.id(state), BlockSurroundings.name(state.getFluidState()), natural, state.canBeReplaced(), holds,
			natural ? tool(state) : null);
	}

	private String tool(BlockState state) {
		ToolChoice.Outcome outcome = NaturalDigging.outcome(player, state);
		if (outcome == ToolChoice.Outcome.DROPS) return null;
		return outcome == ToolChoice.Outcome.WEARS_OUT ? LevelRules.wearsOut() : LevelRules.dropsNothing(Tools.needed(state));
	}

	/** Id of the water or lava next to it, or null. */
	private String beside(BlockPos at) {
		for (Direction side : Direction.values()) {
			String fluid = BlockSurroundings.name(player.level().getFluidState(at.relative(side)));
			if (fluid != null) return fluid;
		}
		return null;
	}

	/** Which block is there. */
	String there(Pos place) {
		return BlockSurroundings.id(state(place));
	}

	/** Whether it is one of the leaves that go when no log is near them. Vanilla: those that a player has placed are persistent. */
	boolean goesByItself(Pos place) {
		return isLeaves(place) && !state(place).getValue(LeavesBlock.PERSISTENT);
	}

	private static boolean isLeaves(BlockState state) {
		return state.getBlock() instanceof LeavesBlock;
	}

	boolean isLeaves(Pos place) {
		return isLeaves(state(place));
	}

	/** Whether it is a part of a tree, a huge fungus or a huge mushroom. */
	boolean isOfTree(Pos place) {
		String id = there(place);
		return NaturalBlocks.LOGS.contains(id) || NaturalBlocks.TREES.contains(id);
	}

	/** Whether nothing gets stuck on it, as on flowers and grass. */
	boolean isPlant(Pos place) {
		return state(place).getCollisionShape(player.level(), BlockSurroundings.at(place)).isEmpty();
	}

	/** How many natural blocks lie right on top of what gets free. */
	int above() {
		Box free = area.free();
		return (int) BlockPos.betweenClosedStream(free.x1(), free.y2() + 1, free.z1(), free.x2(), free.y2() + 1, free.z2())
			.filter(at -> NaturalDigging.isNatural(player.level().getBlockState(at))).count();
	}

	/** Whether the place is one of those that get free, rather than one of the floor or outside. */
	boolean frees(Pos place) {
		return area.frees(place);
	}

	/** Whether who is in the place stands on the floor of the area. */
	boolean isOnTheFloor(Pos place) {
		return area.frees(place) && place.y() == area.free().y1();
	}
}
