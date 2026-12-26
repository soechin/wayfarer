package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.building.Alike;
import wayfarer.core.placing.WantedBlock;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** What there is to know of one kind of block in a design, which is the same for all places where it goes. Client thread only. */
final class Kind {
	/** What a click and a look alone decide, whatever is around the place. */
	private static final Set<String> CLICKED = Set.of("facing", "axis", "half", "type", "rotation", "orientation");

	/** The id of the item that places it. */
	final String item;
	/** One such item. */
	final ItemStack stack;
	/** The block as it is once it is there, as far as that can be said beforehand. */
	final BlockState placed;
	/** Whether it holds only on certain blocks. */
	final boolean held;
	private final Block block;
	private final WantedBlock wanted;
	/** Which blocks do for it, as far as that was asked before: to compare their names takes much longer than to read them. */
	private final Map<BlockState, Boolean> there = new IdentityHashMap<>();
	/** What clicks do, when that is the same everywhere; otherwise null. */
	private final Map<Turning.Click, Boolean> clicks;

	Kind(LocalPlayer player, WantedBlock asked) {
		item = Materials.item(asked.id());
		stack = new ItemStack(Carried.item(item));
		block = Materials.block(asked);
		wanted = Materials.complete(asked, block);
		placed = Materials.placed(wanted, block);
		held = Materials.isHeld(player, placed);
		boolean looksAround = held || block instanceof AbstractBedBlock || block instanceof ChestBlock || !CLICKED.containsAll(wanted.state().keySet());
		clicks = looksAround ? null : new HashMap<>();
	}

	/** Whether that block is as the design wants it. */
	boolean isThere(BlockState state) {
		return there.computeIfAbsent(state, there -> Alike.isThere(wanted, BlockSurroundings.id(there), Carried.id(there.getBlock().asItem()),
			BlockSurroundings.properties(there)));
	}

	/** Whether that is the first one of two slabs that the design wants in one place. */
	boolean isBegun(BlockState state) {
		return isDouble() && state.is(block) && !isThere(state);
	}

	private boolean isDouble() {
		return block instanceof SlabBlock && placed.getValue(SlabBlock.TYPE) == SlabType.DOUBLE;
	}

	/** How many items are still to be placed where that block is. */
	int left(BlockState state) {
		if (isThere(state)) return 0;
		return Alike.each(wanted) - (isBegun(state) ? 1 : 0);
	}

	/** Whether it matters where one clicks to place it. */
	boolean isTurned() {
		return held || !wanted.state().isEmpty();
	}

	/** Which blocks may come to where {@code before} is now: the wanted one, or the first one of two slabs. */
	Predicate<BlockState> next(BlockState before) {
		if (!isTurned()) return _ -> true;
		boolean first = isDouble() && !isBegun(before);
		return state -> isThere(state) || first && state.is(block);
	}

	/** What is known already of clicks for a place where that block is, or null when each place is a matter of its own. */
	Map<Turning.Click, Boolean> clicks(BlockState before) {
		return isBegun(before) ? null : clicks;
	}

	/** The order to place it with an item of that id, which can be one that is alike. */
	WantedBlock order(String item) {
		return new WantedBlock(item, wanted.state());
	}

	/** How a block stands, as far as the design has something to say about that. */
	WantedBlock as(BlockState state) {
		Map<String, String> properties = BlockSurroundings.properties(state);
		Map<String, String> chosen = new LinkedHashMap<>(wanted.state());
		chosen.keySet().retainAll(properties.keySet());
		chosen.replaceAll((name, _) -> properties.get(name));
		return new WantedBlock(BlockSurroundings.id(state), chosen);
	}

	/** Its id, and in brackets the same. */
	String describe(BlockState state) {
		return wanted.describe(BlockSurroundings.id(state), BlockSurroundings.properties(state));
	}
}
