package wayfarer.client.building;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.road.Trees;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.ChangedBlocks;
import wayfarer.client.world.LevelGrid;
import wayfarer.client.world.Tools;
import wayfarer.core.building.BlockLines;
import wayfarer.core.building.LevelArea;
import wayfarer.core.building.LevelRules;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;
import wayfarer.core.road.NaturalBlocks;

import java.util.ArrayList;
import java.util.HashMap;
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
		private Todo() {
			this(new LinkedHashSet<>(), new ArrayList<>(), new ArrayList<>());
		}

		int size() {
			return dig.size() + fill.size();
		}

		private void add(Todo more) {
			dig.addAll(more.dig);
			fill.addAll(more.fill);
			stay.addAll(more.stay);
		}
	}

	private final LevelArea area;
	private final GrownTrees trees;
	private final LevelGrid grid;
	private final ChangedBlocks changes;
	/** What there was to do at the last look in each column, by its lowest place. */
	private final Map<Pos, Todo> columns = new HashMap<>();
	/** What was known then of the kinds of block that are there. */
	private final Map<BlockState, LevelRules.Kind> kinds = new IdentityHashMap<>();

	Terrain(LocalPlayer player, LevelArea area, GrownTrees trees) {
		super(player);
		this.area = area;
		this.trees = trees;
		grid = new LevelGrid(player);
		changes = new ChangedBlocks((ClientLevel) player.level(), area.all());
	}

	@Override
	Box box() {
		return area.all();
	}

	@Override
	Map<Pos, Cell> cells(Pos place) {
		return Map.of(place, area.frees(place) ? Cell.OPEN : Cell.SOLID);
	}

	/** What there is to do in all of it. It looks only at the columns that can have changed since the last time. */
	Todo look() {
		trees.forgetGone(player.level());
		forget(changes.sinceLastTime());
		Box all = area.all();
		Todo todo;
		do {
			todo = new Todo();
			int found = trees.found();
			for (BlockPos column : BlockPos.betweenClosed(all.x1(), all.y1(), all.z1(), all.x2(), all.y1(), all.z2())) {
				todo.add(columns.computeIfAbsent(BlockSurroundings.pos(column), _ -> look(column)));
			}
			// With one more tree, logs in any other column can have grown, too.
			if (trees.found() != found) columns.clear();
		} while (columns.isEmpty());
		return todo;
	}

	/**
	 * Forgets what there was to do in the columns where a block has changed, and in those beside them, because what is beside a block counts as well.
	 *
	 * @param changed null when that can be anywhere
	 */
	private void forget(Set<Pos> changed) {
		if (changed == null || !kinds.entrySet().stream().allMatch(kind -> isStill(kind.getKey(), kind.getValue()))) {
			columns.clear();
			kinds.clear();
			return;
		}
		for (Pos place : changed) {
			Pos column = new Pos(place.x(), area.all().y1(), place.z());
			columns.remove(column);
			column.beside().forEach(columns::remove);
		}
	}

	/** Whether that is still what there is to know of a kind of block. The tools change, and so does the shape of a few blocks that stay the same, such as an opening shulker box. */
	private boolean isStill(BlockState state, LevelRules.Kind before) {
		return !state.getBlock().hasDynamicShape() && before.equals(kind(state, player.blockPosition()));
	}

	/** What there is to do in one column. */
	private Todo look(BlockPos column) {
		Todo todo = new Todo();
		// From the top down, because what is built holds what carries it, also when it stands right on top of the area.
		BlockPos above = column.atY(area.all().y2() + 1);
		LevelRules.Kind there = kind(above);
		String onTop = LevelRules.rightAbove(there, doubt(there, above));
		for (int y = area.all().y2(); y >= area.all().y1(); y--) onTop = look(column.atY(y), onTop, todo);
		return todo;
	}

	/** The same for one place; answers what may be built and stands on top of the next one below, or null. */
	private String look(BlockPos at, String onTop, Todo todo) {
		LevelRules.Kind kind = kind(at);
		boolean floor = at.getY() == area.floor().y1();
		if (!floor && kind.isNothing()) return null;
		Pos pos = BlockSurroundings.pos(at);
		LevelRules.Around around = new LevelRules.Around(doubt(kind, at), beside(at), onTop);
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

	/** Why what is there may be a part of a building although it is natural, or null: only a log can, when it is of no tree. */
	private String doubt(LevelRules.Kind kind, BlockPos at) {
		return NaturalBlocks.LOGS.contains(kind.id()) ? trees.doubt(player.level(), BlockSurroundings.pos(at)) : null;
	}

	private LevelRules.Kind kind(BlockPos at) {
		return kinds.computeIfAbsent(player.level().getBlockState(at), state -> kind(state, at));
	}

	private LevelRules.Kind kind(BlockState state, BlockPos at) {
		boolean natural = NaturalDigging.isNatural(state);
		boolean holds = grid.cell(state, at).isFloor() && !isLeaves(state);
		return new LevelRules.Kind(BlockSurroundings.id(state), BlockSurroundings.name(state.getFluidState()), natural, state.canBeReplaced(), holds,
			natural ? tool(state) : null);
	}

	private String tool(BlockState state) {
		return LevelRules.wrongToolForGround(Tools.outcome(player, state, player.blockPosition()), Tools.needed(state));
	}

	/** Which block is there. */
	String there(Pos place) {
		return BlockSurroundings.id(state(place));
	}

	/** Which water or lava is right on top of the place, or null. */
	String fluidOn(Pos place) {
		return BlockSurroundings.name(state(place.up(1)).getFluidState());
	}

	/** Whether it is one of the leaves that go when no log is near them. */
	boolean goesByItself(Pos place) {
		return Trees.areGrownLeaves(state(place));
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
