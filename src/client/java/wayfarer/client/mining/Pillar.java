package wayfarer.client.mining;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.Ready;
import wayfarer.client.placing.Placing;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.mining.Lode;
import wayfarer.core.mining.MineRules;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.road.FloorBlocks;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/** The blocks that the player places under their own feet to get at the upper logs of a tree, and takes away again. Client thread only. */
final class Pillar {
	private final LocalPlayer player;
	/** What it can be made of: what a road is made of, or else the logs that come from the tree itself. */
	private final List<String> materials;
	/** Those that are there, the highest last. */
	private final Deque<Pos> placed = new ArrayDeque<>();

	Pillar(LocalPlayer player, Lode tree) {
		this.player = player;
		materials = Stream.concat(FloorBlocks.ALL.stream(), Stream.of(tree.drop())).toList();
	}

	/** Whether the player who is in that place stands on it. */
	boolean holds(Pos place) {
		return !placed.isEmpty() && placed.getLast().equals(place.down(1));
	}

	/** Whether that block is a part of it, so that it is none of the tree even where a log of the tree has been. */
	boolean has(Pos block) {
		return placed.contains(block);
	}

	/** How many more blocks it can get with what the player carries. */
	int growth() {
		return Math.min(MineRules.MAX_PILLAR - placed.size(), materials.stream().mapToInt(id -> Carried.count(player, Carried.item(id))).sum());
	}

	/** Whether there is room for the player there on so many blocks, and a whole floor under them. In vines they would hang instead of jump. */
	boolean fits(Grid grid, Pos place, int blocks) {
		if (grid.floor(place) != place.y()) return false;
		for (int y = 0; y <= blocks + 1; y++) {
			Pos at = place.up(y);
			if (grid.cell(at).kind() != Cell.Kind.OPEN || player.level().getBlockState(BlockSurroundings.at(at)).is(BlockTags.CLIMBABLE)) return false;
		}
		return true;
	}

	/** Placing one more where the player stands. */
	Ready raise(Pos place) {
		return Placing.ready(player, BlockSurroundings.at(place), new WantedBlock(material(place).orElseThrow(), Map.of()));
	}

	void raised(Pos place) {
		placed.addLast(place);
	}

	/**
	 * What the player carries that they can take away the soonest, so that they do not stand up there hitting cobblestone with an axe for 10 seconds. Of
	 * two that take equally long, the one that comes first.
	 */
	private Optional<String> material(Pos place) {
		return materials.stream().filter(id -> Carried.count(player, Carried.item(id)) > 0).min(Comparator.comparingInt(id -> ticks(Carried.item(id), place)));
	}

	private int ticks(Item item, Pos place) {
		return Tools.ticks(player, Block.byItem(item).defaultBlockState(), BlockSurroundings.at(place)).orElse(Integer.MAX_VALUE);
	}

	/** Taking away the highest one, on which the player stands. */
	Ready lower() {
		return Breaking.ready(player, BlockSurroundings.at(placed.getLast()), false);
	}

	void lowered() {
		placed.removeLast();
	}

	/** Leaves what is there of it. */
	void leave() {
		placed.clear();
	}
}
