package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.Ready;
import wayfarer.client.placing.Placing;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.HelperBlocks;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The blocks that the player places under their own feet to get at what is higher, and takes away again. Client thread only. */
public final class Pillar {
	/**
	 * Measured: how many ticks it takes to place one block and to stand on it. 96 walks up walls of 2 and 3 blocks, with dirt, cobblestone or netherrack and 4
	 * different tools, against the same walk on level ground: a wall took {@code blocks * (17 + the ticks to dig one) + 19} longer
	 * than a step, and 5 less in 3 of them.
	 */
	private static final int RAISE = 17;

	private final LocalPlayer player;
	/** What it can be made of. */
	private final HelperBlocks blocks;
	/** Those that are there, the highest last. */
	private final Deque<Pos> placed = new ArrayDeque<>();
	/** The ids of all that it was made of so far, also of what is taken away again. */
	private final Set<String> used = new HashSet<>();

	public Pillar(LocalPlayer player, HelperBlocks blocks) {
		this.player = player;
		this.blocks = blocks;
	}

	/** One of the blocks that a road is made of. */
	public static Pillar of(LocalPlayer player) {
		return new Pillar(player, new HelperBlocks(FloorBlocks.ALL, id -> Carried.toPlace(player, Carried.item(id))));
	}

	/** Whether the player who is in that place stands on it. */
	public boolean holds(Pos place) {
		return !placed.isEmpty() && placed.getLast().equals(place.down(1));
	}

	/** Whether that block is a part of it, whatever has been there before. */
	public boolean has(Pos block) {
		return placed.contains(block);
	}

	/** Those that are there, the highest last. */
	public List<Pos> blocks() {
		return List.copyOf(placed);
	}

	/** How many more blocks it can get with what the player can spare. */
	public int growth() {
		return Math.min(HelperBlocks.MAX_PILLAR - placed.size(), carried());
	}

	/** How many blocks for it the player can spare. */
	public int carried() {
		return blocks.all();
	}

	/** Whether there is room for the player there on so many blocks more, and a whole floor under them, see {@link #most}. */
	public boolean fits(Grid grid, Pos place, int higher) {
		return most(grid, place, higher) == higher;
	}

	/**
	 * On how many blocks more there is room for the player there, with a whole floor under them, up to {@code highest}, or -1 when there is none even without
	 * them. In vines they would hang instead of jump, and a block does not come to where a torch, a carpet or a flower is. The blocks of this pillar count
	 * as gone, as they do in {@code grid}.
	 */
	public int most(Grid grid, Pos place, int highest) {
		if (grid.floor(place) != place.y() || !isFree(grid, place) || !isFree(grid, place.up(1))) return -1;
		int most = 0;
		while (most < highest && takesOne(place.up(most)) && isFree(grid, place.up(most + 2))) most++;
		return most;
	}

	private boolean isFree(Grid grid, Pos at) {
		return grid.cell(at).kind() == Cell.Kind.OPEN && !state(at).is(BlockTags.CLIMBABLE);
	}

	private boolean takesOne(Pos at) {
		return placed.contains(at) || state(at).canBeReplaced();
	}

	private BlockState state(Pos at) {
		return player.level().getBlockState(BlockSurroundings.at(at));
	}

	/** Placing one more where the player stands, or anywhere else, to place another block against it. Asks {@link #growth} or {@link #carried} first. */
	public Ready raise(Pos place) {
		String id = material(place);
		used.add(id);
		return Placing.ready(player, BlockSurroundings.at(place), new WantedBlock(id, Map.of()));
	}

	/** Whether the player has placed any of the block with this id for it. */
	public boolean isMadeOf(String id) {
		return used.contains(id);
	}

	/** How many ticks it takes to take away the one that comes next, when it is placed there. Asks {@link #growth} first, too. */
	public int breaking(Pos place) {
		return ticks(Carried.item(material(place)), place);
	}

	/** The same with how long it takes to place it there and to stand on it. */
	public int ticks(Pos place) {
		return RAISE + breaking(place);
	}

	private String material(Pos place) {
		return blocks.choose(id -> ticks(Carried.item(id), place)).orElseThrow();
	}

	public void raised(Pos place) {
		placed.addLast(place);
	}

	private int ticks(Item item, Pos place) {
		return Tools.ticks(player, Block.byItem(item).defaultBlockState(), BlockSurroundings.at(place)).orElse(Integer.MAX_VALUE);
	}

	/** Taking away the highest one, on which the player stands. */
	public Ready lower() {
		return Breaking.ready(player, BlockSurroundings.at(placed.getLast()));
	}

	public void lowered() {
		placed.removeLast();
	}

	/** Leaves what is there of it. */
	public void leave() {
		placed.clear();
	}
}
