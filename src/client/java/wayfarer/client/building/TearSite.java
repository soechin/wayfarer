package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Tools;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.building.BlockLines;
import wayfarer.core.building.LevelRules;
import wayfarer.core.building.TearList;
import wayfarer.core.building.TearRules;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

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
	private final Box box;
	/** The blocks to take away at the last look. */
	private Set<Pos> go = Set.of();
	/** Whether a block holds only on others. */
	private final Map<BlockState, Boolean> hanging = new IdentityHashMap<>();

	/** @param natural whether what the world itself makes goes as well */
	TearSite(LocalPlayer player, TearList list, boolean natural) {
		super(player);
		this.list = list;
		this.natural = natural;
		box = list.box();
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
	Cell cell(Pos place) {
		return Cell.OPEN;
	}

	/**
	 * Looks at all of it. What is known of a kind of block holds for one look, because the tools change.
	 *
	 * @param isHelper whether a block is there only for the work, whatever it is made of
	 */
	Todo look(Predicate<Pos> isHelper) {
		Todo todo = new Todo(new LinkedHashSet<>(), new ArrayList<>());
		Map<BlockState, Kind> kinds = new IdentityHashMap<>();
		for (Pos place : list.places()) {
			BlockState there = state(place);
			if (there.isAir() && !there.is(Blocks.VOID_AIR) || isHelper.test(place)) continue;
			Kind kind = kinds.computeIfAbsent(there, this::kind);
			String id = kind.known().id();
			// Nobody knows whether it is one of them, but it can be.
			if (!there.is(Blocks.VOID_AIR) && !list.names(place, id, kind.item()) || comesWithAnother(place, there, id)) continue;
			String why = TearRules.stays(kind.known(), beside(BlockSurroundings.at(place)), natural);
			if (why == null) todo.go().add(place);
			else todo.stay().add(new BlockLines.Block(place, id, why));
		}
		go = todo.go();
		return todo;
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
		ToolChoice.Outcome outcome = Tools.outcome(player, state, player.blockPosition());
		if (outcome == ToolChoice.Outcome.DROPS) return null;
		return outcome == ToolChoice.Outcome.WEARS_OUT ? LevelRules.wearsOut() : LevelRules.dropsNothing(Tools.needed(state));
	}

	/** Which block is there. */
	String there(Pos place) {
		return BlockSurroundings.id(state(place));
	}

	/** Whether the block there holds only on others, such as a torch or a carpet. Vanilla: it does not survive where there is nothing but air, as above the top of the world. */
	boolean hangs(Pos place) {
		BlockPos inTheAir = player.blockPosition().atY(player.level().getMaxY() + 2);
		return hanging.computeIfAbsent(state(place), state -> !state.canSurvive(player.level(), inTheAir));
	}
}
