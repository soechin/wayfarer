package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import wayfarer.client.control.Ready;
import wayfarer.client.placing.Placing;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.road.Trees;
import wayfarer.client.switching.Switches;
import wayfarer.client.switching.Switching;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Containers;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.building.Alike;
import wayfarer.core.building.Blueprint;
import wayfarer.core.building.Clicks;
import wayfarer.core.building.FillCommands;
import wayfarer.core.building.Hold;
import wayfarer.core.building.LargeChests;
import wayfarer.core.building.LastSeen;
import wayfarer.core.building.Need;
import wayfarer.core.building.Unfinished;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;
import wayfarer.core.placing.WantedBlock;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** A design in the world: which of its blocks are still to be placed, and what is in their places. It looks anew each time. Client thread only. */
final class Site extends Plot {
	/** What is in a place that needs a block. */
	enum Space {
		/** Nothing, or what gives way to a block, such as water or short grass. */
		FREE,
		/** What has to be dug first, and may be: wild plants, and leaves that have grown, which are in the way of nearly every house in a forest. */
		PLANT,
		/** The block itself, which is only to be set by clicks, such as the delay of a repeater. */
		UNSET,
		/** Anything else, which stays. */
		TAKEN
	}

	/**
	 * What clicks do for one place.
	 *
	 * @param blocks what was around it when that was asked
	 */
	private record Around(List<BlockState> blocks, Map<Turning.Click, Boolean> clicks) {
	}

	/** Design choice: so many blocks around the building to look for hoppers of others. Cost: into one that is farther away, where a pillar seldom stands, a helper block can fall. */
	private static final int NEAR = 16;

	private final Blueprint design;
	private final Box box;
	/** What each block of the design is, by its place. */
	private final Map<Pos, Kind> kinds = new HashMap<>();
	/** The places that each of them takes. */
	private final Map<Pos, List<Pos>> places = new HashMap<>();
	private final Map<Pos, Around> around = new HashMap<>();
	/** What of the design holds each block that holds only on certain others, as far as that was asked before. */
	private final Map<Pos, List<Pos>> holders = new HashMap<>();
	/** All blocks of the design in their places. */
	private final Map<BlockPos, BlockState> placed;
	/** Which half of a large chest each chest is, or that it is a single one, as far as the design decides that. */
	private final Map<Pos, String> chests;
	private final LevelGrid grid;
	private final LastSeen<BlockState> seen;
	/** Which sides a block fills, as far as that was asked before. */
	private final Map<BlockState, Set<Pos>> shut = new IdentityHashMap<>();
	/** The places of the floors, walls and roof, and of all else that is there before the player brings in what one uses, and hangs the doors. */
	private final Set<Pos> shell;

	/** @param seen what was in its places before, and from now on also what this finds there */
	Site(LocalPlayer player, Blueprint design, LevelGrid grid, LastSeen<BlockState> seen) {
		super(player);
		this.design = design;
		box = design.box();
		this.grid = grid;
		this.seen = seen;
		Map<WantedBlock, Kind> each = new HashMap<>();
		design.blocks().forEach((place, wanted) -> {
			kinds.put(place, each.computeIfAbsent(wanted, kind -> new Kind(player, kind)));
			places.put(place, design.places(place));
		});
		placed = design.blocks().keySet().stream().collect(Collectors.toMap(BlockSurroundings::at, place -> kind(place).placed));
		chests = LargeChests.types(design.blocks().entrySet().stream().filter(block -> kind(block.getKey()).placed.getBlock() instanceof ChestBlock)
			.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
		shell = design.blocks().keySet().stream().filter(place -> !isDoor(place) && !kind(place).furnishes).collect(Collectors.toSet());
	}

	@Override
	Box box() {
		return box;
	}

	/** The places that have not got their block as far as is known, the lowest first. Those that were never seen count as such. */
	List<Pos> left() {
		return design.blocks().keySet().stream().filter(place -> !kind(place).isThere(lastSeen(place))).toList();
	}

	/** What is there, or was there when the game last knew it. */
	private BlockState lastSeen(Pos place) {
		BlockState there = state(place);
		return Objects.requireNonNullElse(seen.at(place, isLoaded(place) ? there : null), there);
	}

	/** Whether the game knows that place, or has known it before. */
	boolean isKnown(Pos place) {
		return isLoaded(place) || seen.at(place, null) != null;
	}

	/** What the design wants there. */
	Kind kind(Pos place) {
		return kinds.get(place);
	}

	boolean isLoaded(Pos place) {
		return player.level().getChunkSource().hasChunk(SectionPos.blockToSectionCoord(place.x()), SectionPos.blockToSectionCoord(place.z()));
	}

	/** Which block goes to that place, as the design says it. */
	String wanted(Pos place) {
		WantedBlock wanted = design.blocks().get(place);
		return wanted.describe(wanted.id(), wanted.state());
	}

	/** The id of the item that brings the block there, as {@link #needs} names it. */
	String needed(Pos place) {
		return Alike.counted(kind(place).item);
	}

	/**
	 * Tells for each place the id of what the player carries for it, or null; for a block that is there and only to be set, that of the block. It looks for each kind of item
	 * once, so it is for one tick.
	 */
	Function<Pos, String> carried() {
		Map<String, Optional<String>> known = new HashMap<>();
		return place -> isUnset(place) ? kind(place).item : known.computeIfAbsent(kind(place).item, item -> Optional.ofNullable(Materials.carried(player, item))).orElse(null);
	}

	@Override
	Set<Pos> hoppers() {
		Set<Pos> hoppers = kinds.entrySet().stream().filter(block -> block.getValue().placed.getBlock() instanceof HopperBlock).map(Map.Entry::getKey).collect(Collectors.toSet());
		for (int x = SectionPos.blockToSectionCoord(box.x1() - NEAR); x <= SectionPos.blockToSectionCoord(box.x2() + NEAR); x++) {
			for (int z = SectionPos.blockToSectionCoord(box.z1() - NEAR); z <= SectionPos.blockToSectionCoord(box.z2() + NEAR); z++) {
				if (player.level().getChunkSource().hasChunk(x, z)) player.level().getChunk(x, z).getBlockEntities().forEach((at, entity) -> {
					if (entity instanceof HopperBlockEntity) hoppers.add(BlockSurroundings.pos(at));
				});
			}
		}
		return hoppers;
	}

	/** Whether the design has a block for that place, be it only the second half of a door or a bed. */
	boolean has(Pos place) {
		return design.takes(place);
	}

	/** Whether the block that comes to {@code place} is one of the design, and no helper block. */
	boolean isWanted(Pos place) {
		return kinds.containsKey(place);
	}

	@Override
	boolean fills(Pos place) {
		return isWanted(place) && cells(place).get(place).kind() != Cell.Kind.OPEN;
	}

	/** Whether a block of the floors, the walls or the roof is still to come to that place. */
	boolean closesIn(Pos place) {
		return shell.contains(place) && !isSolid(place);
	}

	/** The places that the block at {@code place} takes. */
	List<Pos> places(Pos place) {
		List<Pos> taken = places.get(place);
		return taken == null ? List.of(place) : taken;
	}

	/** What one sees of the block at {@code place} once it is there. A helper block fills its place. */
	VoxelShape shape(Pos place) {
		return isWanted(place) ? kind(place).placed.getShape(player.level(), BlockSurroundings.at(place)) : Shapes.block();
	}

	/** What the block at {@code place} means for walking, in each place that it takes, for one who opens the doors that a click opens. */
	@Override
	Map<Pos, Cell> cells(Pos place) {
		if (!isWanted(place)) return Map.of(place, Cell.SOLID);
		Cell cell = grid.cell(kind(place).placed, BlockSurroundings.at(place));
		Cell opened = cell.kind() != Cell.Kind.DOORWAY ? cell : bars(place) ? Cell.AVOID : Cell.doorway(0, 0);
		return places(place).stream().collect(Collectors.toMap(each -> each, _ -> opened));
	}

	/** The same for all of the building, but for its doors, which come last and can be opened. */
	Map<Pos, Cell> finished() {
		Map<Pos, Cell> cells = new HashMap<>();
		for (Pos place : design.blocks().keySet()) if (!isDoor(place)) cells.putAll(cells(place));
		return cells;
	}

	/** Whether a door goes there, or a gate, which is to be opened to go through. */
	boolean isDoor(Pos place) {
		return isWanted(place) && (kind(place).placed.getBlock() instanceof DoorBlock || kind(place).placed.getBlock() instanceof FenceGateBlock);
	}

	/** As those of {@code goto}, the walks go through no gates. */
	@Override
	boolean bars(Pos place) {
		return isDoor(place) && !(kind(place).placed.getBlock() instanceof DoorBlock door && door.type().canOpenByHand());
	}

	/** What is in the places that the block at {@code place} takes: the worst of it. */
	Space space(Pos place) {
		if (isUnset(place)) return Space.UNSET;
		return places(place).stream().map(each -> each.equals(place) && isBegun(place) ? Space.FREE : spaceAt(each)).max(Comparator.naturalOrder()).orElseThrow();
	}

	/** Whether the first one of two slabs is there. */
	boolean isBegun(Pos place) {
		return kind(place).isBegun(state(place));
	}

	/** Whether the block is there, and only the clicks are missing that set it as the design wants it, such as the delay of a repeater. */
	boolean isUnset(Pos place) {
		return kind(place).isUnset(state(place));
	}

	private Space spaceAt(Pos place) {
		BlockState there = state(place);
		if (Trees.areGrownLeaves(there) && NaturalDigging.isNatural(there)) return Space.PLANT;
		if (!there.getCollisionShape(player.level(), BlockSurroundings.at(place)).isEmpty()) return Space.TAKEN;
		if (there.canBeReplaced()) return Space.FREE;
		return grid.cell(place).kind() == Cell.Kind.OPEN && NaturalDigging.isNatural(there) ? Space.PLANT : Space.TAKEN;
	}

	/** Where the plant is that has to be dug before the block comes to {@code place}. */
	Pos plant(Pos place) {
		return places(place).stream().filter(each -> spaceAt(each) == Space.PLANT).findFirst().orElseThrow();
	}

	@Override
	boolean isDone(Pos place) {
		return isWanted(place) && kind(place).isThere(state(place));
	}

	/**
	 * Whether a helper block can be there for a while, without anything else being done, once a mob that is there has gone. Design choice: where the design has something, only when that
	 * fills the place just as a helper block does, so that whatever is known of what the one hides and closes holds for the other. Cost: beside a row of stairs or chains, it takes
	 * another place.
	 */
	boolean takesHelper(Pos place) {
		return isFreeForHelper(place) && (!has(place) || cells(place).equals(Map.of(place, Cell.SOLID)) && Block.isShapeFullBlock(shape(place)));
	}

	/**
	 * The same for one that comes to a place of the design because the blocks there wait for each other, such as a ring of hoppers. What the design has there has to close a way no less
	 * than a helper block does.
	 */
	boolean takesHelperInRing(Pos place) {
		return isFreeForHelper(place) && has(place) && cells(place).size() == 1 && cells(place).get(place).closesAsFull();
	}

	private boolean isFreeForHelper(Pos place) {
		return spaceAt(place) == Space.FREE && !isWet(place);
	}

	/** Those of these places whose blocks wait for each other, so that nothing but a helper block ever holds the first one. */
	Set<Pos> neverHeld(Collection<Pos> places) {
		return Hold.neverHeld(places, place -> isHeldWithout(place, _ -> false), this::canCome);
	}

	/** What is in the way of the block at {@code place}. */
	String there(Pos place) {
		Pos way = toSecond(kind(place).placed);
		Stream<Pos> second = way == null ? Stream.of() : Stream.of(place.offset(way.x(), way.y(), way.z()));
		Pos taken = Stream.concat(places(place).stream(), second).filter(each -> spaceAt(each) == Space.TAKEN).findFirst().orElseThrow();
		String block = kind(place).describe(state(taken));
		return taken.equals(place) ? block : block + " at " + BlockSurroundings.text(BlockSurroundings.at(taken));
	}

	/** How clicks turn the block at {@code place}, or null when it is all the same, or something is in the way that has to be waited for. */
	@Override
	Turning turning(Pos place) {
		Kind kind = kind(place);
		if (!kind.isTurned() || isUnset(place) || isOccupied(place)) return null;
		BlockState before = state(place);
		// What is in the place, such as a helper block, changes what a click does.
		Map<Turning.Click, Boolean> known = before.canBeReplaced() ? kind.clicks(before) : null;
		return new Turning(player, kind, place, before, next(place), known == null ? around(place).clicks() : known);
	}

	/** What is known of clicks for that place, which is forgotten as soon as there are other blocks around it. */
	private Around around(Pos place) {
		BlockPos at = BlockSurroundings.at(place);
		List<BlockState> blocks = BlockPos.betweenClosedStream(at.offset(-1, -1, -1), at.offset(1, 1, 1)).map(player.level()::getBlockState).toList();
		return around.compute(place, (_, before) -> before != null && before.blocks().equals(blocks) ? before : new Around(blocks, new HashMap<>()));
	}

	/** Whether a click on one of the blocks that are there now can bring the block to {@code place} as it is to stand. */
	boolean canCome(Pos place) {
		Turning turning = turning(place);
		return turning != null && sides(place).anyMatch(turning::canCome);
	}

	/** Whether a click on a helper block at {@code beside} can bring the block to {@code place} as it is to stand. */
	boolean canCome(Pos place, Pos beside) {
		Turning turning = turning(place);
		return turning == null ? !kind(place).isTurned() : turning.canCome(new Clicks.Side(beside, new Pos(place.x() - beside.x(), place.y() - beside.y(), place.z() - beside.z())));
	}

	/** In which ways the block could stand at {@code place} if it were placed against the blocks that are there now. */
	List<WantedBlock> ways(Pos place) {
		Turning turning = turning(place);
		return turning == null ? List.of() : sides(place).flatMap(turning::ways).distinct().toList();
	}

	/** Whether there is something to place the block at {@code place} against that is none of the others. */
	boolean isHeldWithout(Pos place, Predicate<Pos> others) {
		Turning turning = turning(place);
		return sides(place).anyMatch(side -> !others.test(side.block()) && (turning == null || turning.canCome(side)));
	}

	/**
	 * The sides on which the player will click to place the block when what is to hold it is there, such as the underside of a ceiling for a lamp: only for a
	 * block that holds on certain others alone, and only those of blocks that are still to come. Vanilla cannot be asked for a click on a block that is not there.
	 */
	List<Clicks.Side> holding(Pos place) {
		return holders(place).stream().filter(holder -> !isSolid(holder))
			.map(holder -> new Clicks.Side(holder, new Pos(place.x() - holder.x(), place.y() - holder.y(), place.z() - holder.z()))).toList();
	}

	/** The blocks of the design without which that one would not hold in the finished building. */
	private List<Pos> holders(Pos place) {
		return holders.computeIfAbsent(place, _ -> {
			if (!isWanted(place) || !kind(place).held) return List.of();
			BlockPos at = BlockSurroundings.at(place);
			List<BlockState> ways = kind(place).ways().filter(way -> BlockSurroundings.holds(player.level(), placed, at, way)).toList();
			return Hold.around(place).stream().filter(this::isWanted).filter(holder -> {
				Map<BlockPos, BlockState> without = new HashMap<>(placed);
				without.put(BlockSurroundings.at(holder), Blocks.AIR.defaultBlockState());
				return ways.stream().anyMatch(way -> !BlockSurroundings.holds(player.level(), without, at, way));
			}).toList();
		});
	}

	/** The layer below which all has to be there when it is the turn of that place: its own, but for a block that hangs from others above it. */
	int turn(Pos place) {
		return Math.max(place.y(), holders(place).stream().mapToInt(holder -> holder.y() + 1).min().orElse(place.y()));
	}

	/** Against what the block can be placed: all around it, but for one that holds only on certain others and has none of them yet. */
	List<Pos> against(Pos place) {
		return holders(place).isEmpty() || canCome(place) ? Hold.around(place) : holders(place);
	}

	private Stream<Clicks.Side> sides(Pos place) {
		return Stream.of(Direction.values()).map(way -> new Pos(way.getStepX(), way.getStepY(), way.getStepZ()))
			.map(way -> new Clicks.Side(place.offset(-way.x(), -way.y(), -way.z()), way)).filter(side -> isSolid(side.block()));
	}

	/** Begins to place the block at {@code place} with an item of that id. */
	Ready placing(Pos place, String item) {
		Kind kind = kind(place);
		return Placing.ready(player, BlockSurroundings.at(place), kind.order(item), next(place));
	}

	/** Which blocks may come to {@code place} now: of a chest only half of a large one when the other half is there already as a chest of its own, and otherwise only a single one. */
	private Predicate<BlockState> next(Pos place) {
		Predicate<BlockState> next = kind(place).next(state(place));
		BlockState chest = asked(place);
		if (!(chest.getBlock() instanceof ChestBlock)) return next;
		boolean joins = Containers.halves(player.level(), BlockSurroundings.at(place), chest.setValue(ChestBlock.TYPE, ChestType.SINGLE)).anyMatch(chest::equals);
		ChestType type = joins ? chest.getValue(ChestBlock.TYPE) : ChestType.SINGLE;
		return next.and(state -> state.getValue(ChestBlock.TYPE) == type);
	}

	/** The block with all that the design says of it. A chest that has no other half in the design can have one in a single chest of others that is beside it. */
	private BlockState asked(Pos place) {
		BlockState asked = kind(place).asked;
		if (!(asked.getBlock() instanceof ChestBlock)) return asked;
		String type = chests.get(place);
		if (type != null) return Materials.with(asked, ChestBlock.TYPE, type);
		BlockPos at = BlockSurroundings.at(place);
		return Containers.halves(player.level(), at, asked).filter(half -> half.getValue(ChestBlock.FACING) == asked.getValue(ChestBlock.FACING))
			.filter(half -> !isWanted(BlockSurroundings.pos(ChestBlock.getConnectedBlockPos(at, half)))).findFirst().orElse(asked);
	}

	/** Begins to click on the block at {@code place} until it is set as the design wants it. */
	Ready setting(Pos place) {
		BlockPos at = BlockSurroundings.at(place);
		return Switching.ready(player, at, Switches.read(kind(place).placed, at).state());
	}

	/** Whether the block would not stay there, because nothing is below it. */
	boolean falls(Pos place) {
		return BlockSurroundings.comesDown(player.level(), BlockSurroundings.at(place), kind(place).placed);
	}

	/** Whether that is so in the finished building, too. */
	boolean alwaysFalls(Pos place) {
		return falls(place) && !has(place.down(1));
	}

	/** Whether nothing holds the block in the finished building, such as a torch in the air. */
	boolean neverHolds(Pos place) {
		return kind(place).held && kind(place).ways().noneMatch(way -> BlockSurroundings.holds(player.level(), placed, BlockSurroundings.at(place), way));
	}

	/** Whether the block would make a mob of itself and those around it as soon as it is there. */
	boolean wakes(Pos place) {
		return kind(place).placed.getBlock() instanceof CarvedPumpkinBlock pumpkin && pumpkin.canSpawnGolem(player.level(), BlockSurroundings.at(place));
	}

	/** Whether the block that is there fills the whole side toward the place {@code beside}, as a closed door does with the one where its leaf is. */
	boolean shuts(Pos place, Pos beside) {
		return shut.computeIfAbsent(state(place), there -> {
			VoxelShape shape = there.getShape(player.level(), BlockSurroundings.at(place));
			return Stream.of(Direction.values()).filter(side -> Block.isFaceFull(shape, side)).map(side -> new Pos(side.getStepX(), side.getStepY(), side.getStepZ()))
				.collect(Collectors.toSet());
		}).contains(new Pos(beside.x() - place.x(), beside.y() - place.y(), beside.z() - place.z()));
	}

	/** The commands that bring their blocks to those of the places that are {@code chosen}. */
	FillCommands commands(Predicate<Pos> chosen) {
		return new FillCommands(design, chosen);
	}

	/** How the block comes to {@code place} with a command as things are now. */
	FillCommands.Put put(Pos place) {
		BlockState state = standing(place);
		Pos way = toSecond(state);
		String second = way == null ? null : BlockStateParser.serialize(state.hasProperty(BlockStateProperties.BED_PART)
			? state.setValue(BlockStateProperties.BED_PART, BedPart.HEAD) : state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
		return new FillCommands.Put(BlockStateParser.serialize(state), second, way);
	}

	/** From a block to its second half, which a command does not bring along, or null when it has none or is that one itself. */
	private static Pos toSecond(BlockState state) {
		if (state.getValueOrElse(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER) == DoubleBlockHalf.LOWER) return new Pos(0, 1, 0);
		if (state.getValueOrElse(BlockStateProperties.BED_PART, BedPart.HEAD) == BedPart.HEAD) return null;
		Direction head = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		return new Pos(head.getStepX(), 0, head.getStepZ());
	}

	/** Whether a command that brings the block to {@code place} takes nothing away that has to stay. */
	boolean isFree(Pos place) {
		if (isUnset(place)) return true;
		Pos way = toSecond(standing(place));
		return space(place) != Space.TAKEN && (way == null || spaceAt(place.offset(way.x(), way.y(), way.z())) != Space.TAKEN);
	}

	/** How the block stands at {@code place} when no click decides it: as the design says, and otherwise as one that a player places there. */
	private BlockState standing(Pos place) {
		WantedBlock wanted = design.blocks().get(place);
		BlockState state = asked(place);
		BlockPos at = BlockSurroundings.at(place);
		if (kind(place).held && !BlockSurroundings.holds(player.level(), placed, at, state)) {
			// Such as a torch, which holds on to what is there. The fewest differences from the usual one, or it could be a lamp that is lit.
			BlockState usual = state;
			state = kind(place).ways().filter(way -> BlockSurroundings.holds(player.level(), placed, at, way))
				.min(Comparator.comparingLong(way -> Kind.differences(usual, way))).orElse(usual);
		}
		if (state.getBlock() instanceof DoorBlock && !wanted.state().containsKey(BlockStateProperties.DOOR_HINGE.getName())) {
			// Vanilla: DoorBlock.getHinge, for two doors that open together.
			Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
			boolean second = state.is(placed.getOrDefault(at.relative(facing.getCounterClockWise()), Blocks.AIR.defaultBlockState()).getBlock())
				&& !state.is(placed.getOrDefault(at.relative(facing.getClockWise()), Blocks.AIR.defaultBlockState()).getBlock());
			state = state.setValue(BlockStateProperties.DOOR_HINGE, second ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
		}
		// Vanilla: LeavesBlock.getStateForPlacement, without which they would wither, and that of all blocks that can stand in water.
		if (state.hasProperty(BlockStateProperties.PERSISTENT) && !wanted.state().containsKey(BlockStateProperties.PERSISTENT.getName())) {
			state = state.setValue(BlockStateProperties.PERSISTENT, true);
		}
		if (state.hasProperty(BlockStateProperties.WATERLOGGED) && !wanted.state().containsKey(BlockStateProperties.WATERLOGGED.getName())) {
			state = state.setValue(BlockStateProperties.WATERLOGGED, player.level().getFluidState(at).isSourceOfType(Fluids.WATER));
		}
		return state;
	}

	/** Whether the block would hold there with what is around it now. */
	boolean holdsNow(Pos place) {
		return !kind(place).held || standing(place).canSurvive(player.level(), BlockSurroundings.at(place));
	}

	/** Whether the block that is there is the one that the design wants, however it stands. */
	boolean isSameBlock(Pos place) {
		return state(place).is(standing(place).getBlock());
	}

	/** Whether the block can make a mob of itself and others. */
	boolean canWake(Pos place) {
		return kind(place).placed.getBlock() instanceof CarvedPumpkinBlock;
	}

	/** How many items the block at {@code place} still takes. */
	int itemsLeft(Pos place) {
		return kind(place).left(state(place));
	}

	/** What the design takes now. */
	List<Need> needs() {
		return Need.of(design.blocks(), place -> kind(place).left(lastSeen(place)), place -> kind(place).isUnset(lastSeen(place)), Materials::item, item -> Materials.count(player, item));
	}

	/**
	 * Those of the helper blocks that an earlier call has left which are still there, as far as the game knows: somebody else may have taken them away, or the
	 * building has a block there by now.
	 *
	 * @param helpers each with its id
	 */
	Map<Pos, String> stillThere(Map<Pos, String> helpers) {
		Map<Pos, String> there = new LinkedHashMap<>(helpers);
		there.entrySet().removeIf(helper -> isLoaded(helper.getKey()) && (!BlockSurroundings.id(state(helper.getKey())).equals(helper.getValue()) || isDone(helper.getKey())));
		return there;
	}

	/** @param helpers the helper blocks that are there, each with its id */
	Unfinished unfinished(List<Need> needs, Map<Pos, String> helpers) {
		return Unfinished.of(player.level().dimension().identifier().toString(), design, needs, helpers);
	}
}
