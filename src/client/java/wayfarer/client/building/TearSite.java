package wayfarer.client.building;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ChangedBlocks;
import wayfarer.client.world.Tools;
import wayfarer.core.building.BlockLines;
import wayfarer.core.building.Hold;
import wayfarer.core.building.LevelRules;
import wayfarer.core.building.TearList;
import wayfarer.core.building.TearRules;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;
import wayfarer.core.road.NaturalBlocks;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** What is to be taken down in the world: which of the named blocks still stand, and which of them stay. Client thread only. */
final class TearSite extends Plot {
	/**
	 * What there is to do at the moment.
	 *
	 * @param go   blocks to take away
	 * @param stay named ones that stay, each with the reason
	 */
	record Todo(Set<Pos> go, List<BlockLines.Block> stay) {
	}

	/** @param item id of the item that places the block */
	private record Kind(String item, TearRules.Kind known) {
	}

	private final TearList list;
	private final boolean natural;
	/** The helper blocks that an earlier call has left, each with its id. Whatever they are made of, the world has not made them. */
	private final Map<Pos, String> placed;
	private final Box box;
	private final ChangedBlocks changes;
	/** What was known at the last look of the kinds of block that are there. */
	private final Map<BlockState, Kind> kinds = new IdentityHashMap<>();
	/** The blocks that were to go then, and those that were to stay, helper blocks among them. */
	private final SortedSet<Pos> going = new TreeSet<>(Pos.UPWARD);
	private final SortedMap<Pos, BlockLines.Block> staying = new TreeMap<>(Pos.UPWARD);
	/** Where there was none of them when that place was last loaded. */
	private final Set<Pos> none = new HashSet<>();
	/** The blocks to take away at the last look. */
	private Set<Pos> go = Set.of();
	/** Whether a block holds only on others. */
	private final Map<BlockState, Boolean> hanging = new IdentityHashMap<>();

	/**
	 * @param natural whether what the world itself makes goes as well
	 * @param placed  the helper blocks that an earlier call has left, each with its id
	 */
	TearSite(LocalPlayer player, TearList list, boolean natural, Map<Pos, String> placed) {
		super(player);
		this.list = list;
		this.natural = natural;
		this.placed = placed;
		box = list.box();
		changes = new ChangedBlocks((ClientLevel) player.level(), box);
	}

	@Override
	Box box() {
		return box;
	}

	/** The list can name a wide box with much ground in it, so only what is to go does not count: whoever stands there needs another place to be in the end. */
	@Override
	boolean isWithin(Pos place) {
		return go.contains(place) || go.contains(place.down(1));
	}

	@Override
	Map<Pos, Cell> cells(Pos place) {
		return Map.of(place, Cell.OPEN);
	}

	/**
	 * What there is to do in all of it. It looks only at the blocks that can have changed since the last time, and those beside them.
	 *
	 * @param isHelper whether a block is there only for the work, whatever it is made of
	 */
	Todo look(Predicate<Pos> isHelper) {
		Set<Pos> changed = changes.sinceLastTime();
		if (changed == null || !kinds.entrySet().stream().allMatch(kind -> kind.getValue().equals(kind(kind.getKey())))) {
			// The tools change, and with them what there is to know of a kind of block.
			kinds.clear();
			list.places().forEach(this::look);
		} else {
			changed.stream().flatMap(place -> Stream.concat(Stream.of(place), Hold.around(place).stream())).filter(list.places()::contains).forEach(this::look);
		}
		go = going.stream().filter(isHelper.negate()).collect(Collectors.toCollection(LinkedHashSet::new));
		return new Todo(go, staying.values().stream().filter(block -> !isHelper.test(block.pos())).toList());
	}

	/** Takes note of what is to become of the block in that place. */
	private void look(Pos place) {
		going.remove(place);
		staying.remove(place);
		BlockState there = state(place);
		boolean isLoaded = !there.is(Blocks.VOID_AIR);
		if (!isLoaded && none.contains(place)) return;
		none.remove(place);
		if (isLoaded && !isNamed(place, there)) {
			none.add(place);
			return;
		}
		// Of one that is not loaded nobody knows whether it is one of them, but it can be.
		Kind kind = kinds.computeIfAbsent(there, this::kind);
		String id = kind.known().id();
		if (comesWithAnother(place, there, id)) return;
		BlockPos at = BlockSurroundings.at(place);
		Pos other = otherHalf(place);
		boolean staysWhole = other != null && list.leavesOpen(other) && state(other).is(there.getBlock());
		String why = staysWhole ? BlockSurroundings.name(player.level(), BlockSurroundings.at(other)) + NaturalBlocks.GOES_WITH_IT
			: TearRules.stays(kind.known(), beside(at), BlockSurroundings.fluidLeft(player, at), natural || isPlaced(place));
		if (why == null) going.add(place);
		else staying.put(place, new BlockLines.Block(place, id, why));
	}

	private boolean isNamed(Pos place, BlockState there) {
		if (there.isAir()) return false;
		Kind kind = kinds.computeIfAbsent(there, this::kind);
		return list.names(place, kind.known().id(), kind.item());
	}

	/** Whether nobody knows what is there, because that place is not loaded. */
	static boolean isUnknown(BlockLines.Block block) {
		return block.kind().equals(LevelRules.UNKNOWN);
	}

	/** Whether there can be more of them right beside that place, where the world is not loaded. */
	boolean goesOnUnseen(Pos place) {
		return place.beside().stream().map(staying::get).anyMatch(block -> block != null && isUnknown(block));
	}

	/** Whether one of these is there. */
	private boolean isPlaced(Pos place) {
		return there(place).equals(placed.get(place));
	}

	/** Those of them that are to go. */
	Set<Pos> helpers() {
		return go.stream().filter(this::isPlaced).collect(Collectors.toSet());
	}

	/** Whether it is the second half of a door or a bed whose first one is named as well, so that the two count as one. */
	private boolean comesWithAnother(Pos place, BlockState there, String id) {
		if (!TearList.isSecondHalf(id, BlockSurroundings.properties(there))) return false;
		Pos first = otherHalf(place);
		return first != null && state(first).is(there.getBlock()) && list.names(first, id, Carried.id(there.getBlock().asItem()));
	}

	/** Where the other half of the door or the bed there is, or null when it is neither. */
	Pos otherHalf(Pos place) {
		return TearList.otherHalf(place, there(place), BlockSurroundings.properties(state(place)));
	}

	private Kind kind(BlockState state) {
		boolean made = NaturalDigging.isNatural(state);
		return new Kind(Carried.id(state.getBlock().asItem()), new TearRules.Kind(BlockSurroundings.id(state), BlockSurroundings.name(state.getFluidState()), made,
			canHoldThings(state), made && !natural ? null : tool(state)));
	}

	/**
	 * Whether players put things into such a block. Vanilla: what holds items can be emptied ({@code Clearable}), such as every {@code Container}, a campfire
	 * and a lectern. An ender chest holds nothing itself, but opens like a chest, and drops only obsidian without silk touch.
	 */
	private static boolean canHoldThings(BlockState state) {
		if (state.getBlock() instanceof AbstractChestBlock) return true;
		return state.getBlock() instanceof EntityBlock block && block.newBlockEntity(BlockPos.ZERO, state) instanceof Clearable;
	}

	/** What is wrong with the tools for it, or null. */
	private String tool(BlockState state) {
		return LevelRules.wrongTool(Tools.outcome(player, state, player.blockPosition()), Tools.needed(state));
	}

	/** Which block is there. */
	String there(Pos place) {
		return BlockSurroundings.id(state(place));
	}

	/** Whether the block there holds only on others, such as a torch or a carpet. */
	boolean hangs(Pos place) {
		return hanging.computeIfAbsent(state(place), state -> Materials.isHeld(player, state));
	}
}
