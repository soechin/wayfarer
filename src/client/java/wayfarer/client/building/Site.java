package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.building.Alike;
import wayfarer.core.building.Blueprint;
import wayfarer.core.building.Need;
import wayfarer.core.building.Unfinished;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;
import wayfarer.core.placing.WantedBlock;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** A design in the world: which of its blocks are still to be placed, and what is in their places. It looks anew each time. Client thread only. */
final class Site {
	/** What is in a place that needs a block. */
	enum Space {
		/** Nothing, or what gives way to a block, such as water or short grass. */
		FREE,
		/** What has to be dug first, and may be. */
		PLANT,
		/** Anything else, which stays. */
		TAKEN
	}

	/**
	 * What there is to know of one kind of block in the design.
	 *
	 * @param item  id of the item that places it
	 * @param there which blocks do for it, as far as that was asked before: to compare their names takes much longer than to read them
	 */
	private record Kind(String item, BlockState placed, Map<BlockState, Boolean> there) {
	}

	private final LocalPlayer player;
	private final Blueprint design;
	private final Map<WantedBlock, Kind> kinds = new HashMap<>();
	private final LevelGrid grid;

	Site(LocalPlayer player, Blueprint design, LevelGrid grid) {
		this.player = player;
		this.design = design;
		this.grid = grid;
	}

	Box box() {
		return design.box();
	}

	int all() {
		return design.blocks().size();
	}

	/** The places that have not got their block, the lowest first. Those that are not loaded count as such. */
	List<Pos> left() {
		return design.blocks().entrySet().stream().filter(place -> !isThere(place.getKey(), place.getValue())).map(Map.Entry::getKey).toList();
	}

	private boolean isThere(Pos place, WantedBlock wanted) {
		Kind kind = kind(wanted);
		return kind.there().computeIfAbsent(state(place), there -> Alike.isThere(wanted, BlockSurroundings.id(there), Carried.id(there.getBlock().asItem()),
			BlockSurroundings.properties(there)));
	}

	private Kind kind(WantedBlock wanted) {
		return kinds.computeIfAbsent(wanted, kind -> new Kind(Materials.item(kind.id()), Materials.placed(kind), new IdentityHashMap<>()));
	}

	private Kind kind(Pos place) {
		return kind(design.blocks().get(place));
	}

	private BlockState state(Pos place) {
		return player.level().getBlockState(BlockSurroundings.at(place));
	}

	boolean isLoaded(Pos place) {
		return player.level().getChunkSource().hasChunk(SectionPos.blockToSectionCoord(place.x()), SectionPos.blockToSectionCoord(place.z()));
	}

	/** Which block goes to that place, by the id in the design. */
	String wanted(Pos place) {
		return design.blocks().get(place).id();
	}

	/** Tells for each place the id of what the player carries for it, or null. It looks for each kind of item once, so it is for one tick. */
	Function<Pos, String> carried() {
		Map<String, Optional<String>> known = new HashMap<>();
		return place -> known.computeIfAbsent(kind(place).item(), item -> Optional.ofNullable(Materials.carried(player, item))).orElse(null);
	}

	/** Whether the design has a block for that place. */
	boolean has(Pos place) {
		return design.blocks().containsKey(place);
	}

	/** What its block means there for walking. */
	Cell cell(Pos place) {
		return grid.cell(kind(place).placed(), BlockSurroundings.at(place));
	}

	Space space(Pos place) {
		BlockState there = state(place);
		if (!there.getCollisionShape(player.level(), BlockSurroundings.at(place)).isEmpty()) return Space.TAKEN;
		if (there.canBeReplaced()) return Space.FREE;
		return grid.cell(place).kind() == Cell.Kind.OPEN && NaturalDigging.isNatural(there) ? Space.PLANT : Space.TAKEN;
	}

	/** Whether a block can go there without anything else being done, whether the design has one for it or not. */
	boolean isFree(Pos place) {
		return space(place) == Space.FREE && !isOccupied(place);
	}

	/** What is in the way there, and in brackets how it stands when only that is wrong. */
	String there(Pos place) {
		WantedBlock wanted = design.blocks().get(place);
		String id = BlockSurroundings.id(state(place));
		return id.equals(wanted.id()) ? wanted.describe(id, BlockSurroundings.properties(state(place))) : id;
	}

	/** Whether the block would not stay there, because nothing is below it. */
	boolean falls(Pos place) {
		return BlockSurroundings.falls(kind(place).placed()) && FallingBlock.isFree(state(place.down(1)));
	}

	/** Whether there is a block to place others against. */
	boolean isSolid(Pos place) {
		BlockState there = state(place);
		return !there.canBeReplaced() && !there.getShape(player.level(), BlockSurroundings.at(place)).isEmpty();
	}

	/** Whether something is there that keeps blocks out and may go away, such as a mob. */
	boolean isOccupied(Pos place) {
		return !player.level().getEntities(player, new AABB(BlockSurroundings.at(place)), entity -> entity.blocksBuilding).isEmpty();
	}

	/** Whether water or lava is there or beside it, so that whoever takes a block away there lets it flow. */
	boolean isWet(Pos place) {
		BlockPos at = BlockSurroundings.at(place);
		return BlockPos.betweenClosedStream(at.offset(-1, -1, -1), at.offset(1, 1, 1)).filter(near -> near.distManhattan(at) <= 1)
			.anyMatch(near -> !player.level().getFluidState(near).isEmpty());
	}

	List<Need> needs(List<Pos> left) {
		return Need.of(design.blocks(), new HashSet<>(left), Materials::item, item -> Materials.count(player, item));
	}

	Unfinished unfinished(List<Need> needs) {
		return Unfinished.of(player.level().dimension().identifier().toString(), design, needs);
	}
}
