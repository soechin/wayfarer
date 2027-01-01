package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.building.Alike;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.Directions;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ToolResult;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/** What the ids in a design stand for in the game, and what the player carries of it. Client thread only. */
final class Materials {
	/** Vanilla: the properties that go by where the player looks when they place a block ({@code getStateForPlacement}), of which each block has one at most. */
	private static final List<Property<?>> DIRECTIONS = List.of(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.FACING, BlockStateProperties.FACING_HOPPER,
		BlockStateProperties.ORIENTATION, BlockStateProperties.ROTATION_16);
	/** Design choice: how a log, a slab, stairs or a trapdoor stands of which the design does not say it is as vanilla has it by default: upright, or low. Cost: none, it can be said. */
	private static final List<Property<?>> USUAL = List.of(BlockStateProperties.AXIS, BlockStateProperties.SLAB_TYPE, BlockStateProperties.HALF);
	/** Vanilla: what changes with the blocks beside it ({@code updateShape}), such as the corners of stairs. {@code inspect_area} tells it, but nobody chooses it. */
	private static final Set<String> BY_NEIGHBORS = Set.of("shape", "in_wall", "snowy", "distance");
	/** The same for chests: whether it is one half of a large one. */
	private static final String HALF_OF_CHEST = "type";
	/** The same for fences, panes and walls, but not for what hangs on these sides. */
	private static final Set<String> SIDES = Set.of("north", "east", "south", "west", "up", "down");

	/**
	 * Vanilla: how far a vine or kelp still grows is a matter of chance when it is placed ({@code GrowingPlantHeadBlock.getStateForPlacement}), and how thick bamboo is and
	 * which leaves it has comes as it grows ({@code BambooStalkBlock.growBamboo}).
	 */
	private static final Set<String> BY_GROWING = Set.of("age", "leaves", "stage");

	private Materials() {
	}

	/** Why the player cannot build with these, whatever they carry and wherever it is, or null. */
	static ToolResult refusal(LocalPlayer player, Collection<WantedBlock> blocks) {
		List<WantedBlock> kinds = blocks.stream().distinct().toList();
		ToolResult unknown = BuildRules.unknown(kinds.stream().map(WantedBlock::id).distinct().map(Materials::asked).toList());
		if (unknown != null) return unknown;
		return kinds.stream().map(kind -> BuildRules.misnamed(kind, properties(kind.id()))).filter(Objects::nonNull).findFirst()
			.orElseGet(() -> Directions.refusal(kinds.stream().map(kind -> undirected(player, kind)).filter(Objects::nonNull).distinct().toList()));
	}

	private static BuildRules.Asked asked(String id) {
		Item item = placedAs(id);
		Block named = named(id);
		// Vanilla: a cauldron with water in it belongs to the item of the empty one. A torch and a sign have one for the wall, too, which that item places.
		boolean other = named != null && item instanceof BlockItem placing && !(item instanceof StandingAndWallBlockItem) && placing.getBlock() != named;
		return new BuildRules.Asked(id, item != null, item instanceof BlockItem && !other, other ? Carried.id(item) : null);
	}

	/** The block with that id, or null. */
	private static Block named(String id) {
		return BlockSurroundings.block(Alike.placedAs(id));
	}

	/**
	 * What the design has to say of the block, or null when it says enough. What something holds, such as a
	 * ladder, goes by that, but a door, a repeater and what can be turned a little, such as a sign, stands on the ground in any direction.
	 */
	private static Directions.Block undirected(LocalPlayer player, WantedBlock wanted) {
		BlockState placed = block(wanted).defaultBlockState();
		Property<?> direction = DIRECTIONS.stream().filter(placed::hasProperty).findFirst().orElse(null);
		if (direction == null || wanted.state().containsKey(direction.getName())) return null;
		boolean free = placed.getBlock() instanceof DoorBlock || placed.getBlock() instanceof DiodeBlock || direction == BlockStateProperties.ROTATION_16;
		return isHeld(player, placed) && !free ? null
			: new Directions.Block(wanted.id(), direction.getName(), values(direction), BlockSurroundings.properties(placed).get(direction.getName()));
	}

	/**
	 * Whether the block holds only on certain others. Vanilla: such a one does not survive where there is nothing but air, as above the top of the world.
	 */
	static boolean isHeld(LocalPlayer player, BlockState placed) {
		return !placed.canSurvive(player.level(), player.blockPosition().atY(player.level().getMaxY() + 2));
	}

	/** The item that places what the AI calls so, which can be the id of a block or of an item, or null if there is neither. Air when no item does. */
	private static Item placedAs(String id) {
		Block block = named(id);
		if (block != null) return block.asItem();
		return Carried.item(id) instanceof BlockItem item ? item : null;
	}

	/** The id of that item. */
	static String item(String id) {
		return Carried.id(placedAs(id));
	}

	/** The blocks that the item can become, such as a torch on the floor and one on a wall, the one with that id first. */
	static Stream<Block> blocks(String id) {
		Item item = placedAs(id);
		Block named = named(id);
		return Stream.concat(Stream.of(named == null ? ((BlockItem) item).getBlock() : named),
			Item.BY_BLOCK.entrySet().stream().filter(entry -> entry.getValue() == item).map(Map.Entry::getKey)).distinct();
	}

	/** What can be said of such a block, with the values that there are. */
	private static Map<String, List<String>> properties(String id) {
		Map<String, List<String>> properties = new LinkedHashMap<>();
		blocks(id).flatMap(block -> block.getStateDefinition().getProperties().stream()).forEach(property -> properties.putIfAbsent(property.getName(), values(property)));
		return properties;
	}

	private static <T extends Comparable<T>> List<String> values(Property<T> property) {
		return property.getPossibleValues().stream().map(property::getName).toList();
	}

	/** Which of them the AI means: the first one that has all properties that it names. */
	static Block block(WantedBlock wanted) {
		return blocks(wanted.id()).filter(block -> wanted.state().keySet().stream().allMatch(name -> block.getStateDefinition().getProperty(name) != null)).findFirst()
			.orElseGet(() -> blocks(wanted.id()).findFirst().orElseThrow());
	}

	/** How the block is to stand: as the design says, as is usual where it does not say it, and without what the blocks beside it decide. */
	static WantedBlock complete(WantedBlock wanted, Block block) {
		Map<String, String> state = new LinkedHashMap<>(wanted.state());
		boolean hangs = block instanceof VineBlock || block instanceof MultifaceBlock;
		state.keySet().removeIf(name -> BY_NEIGHBORS.contains(name) || !hangs && SIDES.contains(name) || block instanceof ChestBlock && name.equals(HALF_OF_CHEST)
			|| (block instanceof GrowingPlantHeadBlock || block instanceof BambooStalkBlock) && BY_GROWING.contains(name));
		Map<String, String> usual = BlockSurroundings.properties(block.defaultBlockState());
		USUAL.stream().filter(block.defaultBlockState()::hasProperty).forEach(property -> state.putIfAbsent(property.getName(), usual.get(property.getName())));
		return new WantedBlock(wanted.id(), state);
	}

	/** The block when it stands like that. */
	static BlockState placed(WantedBlock complete, Block block) {
		BlockState placed = block.defaultBlockState();
		for (Map.Entry<String, String> named : complete.state().entrySet()) placed = with(placed, block.getStateDefinition().getProperty(named.getKey()), named.getValue());
		return placed;
	}

	/** The same block with another value of that property, if there is such a one. */
	static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
		return property == null ? state : property.getValue(value).map(known -> state.setValue(property, known)).orElse(state);
	}

	/** How many of them the player can place. */
	static int count(LocalPlayer player, String item) {
		return Carried.toPlace(player, Carried.item(item));
	}

	/** The id of what the player carries to place for that item, which can be one that is alike, or null. */
	static String carried(LocalPlayer player, String item) {
		return Alike.of(item).stream().filter(id -> count(player, id) > 0).findFirst().orElse(null);
	}
}
