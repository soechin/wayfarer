package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;
import wayfarer.client.switching.Switches;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.building.Alike;
import wayfarer.core.placing.WantedBlock;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** What there is to know of one kind of block in a design, which is the same for all places where it goes. Client thread only. */
final class Kind {
	/** What a click and a look alone decide, whatever is around the place. */
	private static final Set<String> CLICKED = Set.of("facing", "axis", "half", "type", "rotation", "orientation");

	/** Vanilla: the property that says how a rail lies. That of stairs with the same name is a matter of the ones beside them. */
	private static final String LINE = "shape";

	/** The id of the item that places it. */
	final String item;
	/** One such item. */
	final ItemStack stack;
	/** The block as it is once it is there, as far as that can be said beforehand. */
	final BlockState placed;
	/** The same with all that the design says of it, also of what the blocks beside it decide. */
	final BlockState asked;
	/** Whether it holds only on certain blocks. */
	final boolean held;
	private final Block block;
	private final WantedBlock wanted;
	/** Whether one uses it, or something else holds it, so that it is no part of a wall or a roof. */
	final boolean furnishes;
	/** What clicks on the block set once it is there, such as the delay of a repeater, or null when there is no such thing, or the design does not say it. */
	private final Property<?> set;
	/** Along which axis a rail is to lie, or null when that does not matter. */
	private final Direction.Axis line;
	/** Which blocks do for it, as far as that was asked before: to compare their names takes much longer than to read them. */
	private final Map<BlockState, Boolean> there = new IdentityHashMap<>();
	/** What clicks do, when that is the same everywhere; otherwise null. */
	private final Map<Turning.Click, Boolean> clicks;

	Kind(LocalPlayer player, WantedBlock asked) {
		item = Materials.item(asked.id());
		stack = new ItemStack(Carried.item(item));
		block = Materials.block(asked);
		wanted = Materials.complete(asked, block);
		line = block instanceof BaseRailBlock ? line(asked.state().get(LINE)) : null;
		placed = Materials.placed(wanted, block);
		this.asked = Materials.placed(asked, block);
		Property<?> byClicks = Switches.set(placed);
		set = byClicks != null && wanted.state().containsKey(byClicks.getName()) ? byClicks : null;
		held = Materials.isHeld(player, placed);
		// Vanilla: what opens a screen has a menu, and what keeps something has a block entity.
		furnishes = held || block instanceof AbstractBedBlock || placed.hasBlockEntity() || placed.getMenuProvider(player.level(), player.blockPosition()) != null;
		boolean looksAround = held || block instanceof AbstractBedBlock || block instanceof ChestBlock || !CLICKED.containsAll(wanted.state().keySet());
		clicks = looksAround ? null : new HashMap<>();
	}

	/** Whether that block is as the design wants it. */
	boolean isThere(BlockState state) {
		return there.computeIfAbsent(state, there -> {
			String id = Alike.placedAs(BlockSurroundings.id(there));
			return Alike.isThere(wanted, id, Carried.id(BlockSurroundings.block(id).asItem()), BlockSurroundings.properties(there));
		});
	}

	/** The ways in which the block can stand that the design wants. */
	Stream<BlockState> ways() {
		return Materials.blocks(wanted.id()).flatMap(block -> block.getStateDefinition().getPossibleStates().stream()).filter(this::isThere);
	}

	/** Whether that is the first one of two slabs that the design wants in one place. */
	boolean isBegun(BlockState state) {
		return isDouble() && state.is(block) && !isThere(state);
	}

	/** Whether the block is there, and only the clicks are missing that set it. */
	boolean isUnset(BlockState state) {
		return !isThere(state) && isThere(set(state));
	}

	/** What clicks make of a block that has just been placed. */
	private BlockState set(BlockState state) {
		return set == null || !state.is(block) ? state : with(state, set);
	}

	private <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property) {
		return state.setValue(property, placed.getValue(property));
	}

	/**
	 * Whether a rail comes to lie along the wanted line. Vanilla: that goes by where the player looks ({@code BaseRailBlock.getStateForPlacement}), and the
	 * rails beside it can turn it afterwards, so it matters only while it is placed, and not for a curve.
	 */
	private boolean isAlong(BlockState state) {
		return line == null || line.equals(line(BlockSurroundings.properties(state).get(LINE)));
	}

	/** Along which axis a rail of that shape lies, or null for a curve and when nothing is said about it. */
	private static Direction.Axis line(String shape) {
		RailShape rail = Stream.of(RailShape.values()).filter(known -> known.getName().equals(shape)).findFirst().orElse(null);
		return switch (rail) {
			case NORTH_SOUTH, ASCENDING_NORTH, ASCENDING_SOUTH -> Direction.Axis.Z;
			case EAST_WEST, ASCENDING_EAST, ASCENDING_WEST -> Direction.Axis.X;
			case null, default -> null;
		};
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

	/** Which blocks may come to where {@code before} is now: the wanted one, also when it is still to be set, or the first one of two slabs. */
	Predicate<BlockState> next(BlockState before) {
		if (!isTurned()) return _ -> true;
		boolean first = isDouble() && !isBegun(before);
		return state -> isThere(set(state)) && isAlong(state) || first && state.is(block);
	}

	/** What is known already of clicks for a place where that block is, or null when each place is a matter of its own. */
	Map<Turning.Click, Boolean> clicks(BlockState before) {
		return isBegun(before) ? null : clicks;
	}

	/** The order to place it with an item of that id, which can be one that is alike. */
	WantedBlock order(String item) {
		return new WantedBlock(item, wanted.state());
	}

	/** How a block stands once it is set, as far as the design has something to say about that. */
	WantedBlock as(BlockState placed) {
		BlockState state = set(placed);
		Map<String, String> properties = BlockSurroundings.properties(state);
		Map<String, String> chosen = new LinkedHashMap<>(wanted.state());
		chosen.keySet().retainAll(properties.keySet());
		chosen.replaceAll((name, _) -> properties.get(name));
		return new WantedBlock(BlockSurroundings.id(state), chosen);
	}

	/** In how many properties the two differ, where one that only one of them has counts as well, as another block does. */
	static long differences(BlockState usual, BlockState way) {
		Map<String, String> before = BlockSurroundings.properties(usual);
		Map<String, String> after = BlockSurroundings.properties(way);
		return Stream.concat(before.keySet().stream(), after.keySet().stream()).distinct().filter(name -> !Objects.equals(before.get(name), after.get(name))).count()
			+ (usual.is(way.getBlock()) ? 0 : 1);
	}

	/** Its id, and in brackets the same. */
	String describe(BlockState state) {
		return wanted.describe(BlockSurroundings.id(state), BlockSurroundings.properties(state));
	}
}
