package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.building.Alike;
import wayfarer.core.building.BuildRules;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ToolResult;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/** What the ids in a design stand for in the game, and what the player carries of it. Client thread only. */
final class Materials {
	/**
	 * Vanilla: what goes by where the player clicks and looks when they place a block ({@code getStateForPlacement}). Without the way it is to stand, logs would
	 * lie among others that stand. Doors and beds, which take two places, have a direction as well.
	 */
	private static final Set<Property<?>> CLICKED = Set.of(BlockStateProperties.FACING, BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.FACING_HOPPER,
		BlockStateProperties.ORIENTATION, BlockStateProperties.AXIS, BlockStateProperties.ROTATION_16, BlockStateProperties.SLAB_TYPE);

	private Materials() {
	}

	/** Why the player cannot build with these, whatever they carry and wherever it is, or null. */
	static ToolResult refusal(LocalPlayer player, Collection<WantedBlock> blocks) {
		List<WantedBlock> kinds = blocks.stream().distinct().toList();
		ToolResult unknown = BuildRules.unknown(kinds.stream().map(WantedBlock::id).distinct().map(Materials::asked).toList());
		return unknown != null ? unknown : BuildRules.notYet(kinds.stream().filter(kind -> !standsAnyhow(player, kind))
			.map(kind -> kind.describe(kind.id(), kind.state())).toList());
	}

	private static BuildRules.Asked asked(String id) {
		Item item = placedAs(id);
		return new BuildRules.Asked(id, item != null, item instanceof BlockItem);
	}

	/**
	 * Whether the block stands in one way only and needs nothing beside it. The one place that decides what {@code build} does not place yet. Vanilla: what
	 * needs a block to hold it does not survive where there is nothing but air, as above the top of the world.
	 */
	private static boolean standsAnyhow(LocalPlayer player, WantedBlock wanted) {
		BlockState placed = placed(wanted);
		BlockPos inTheAir = player.blockPosition().atY(player.level().getMaxY() + 2);
		return wanted.state().isEmpty() && CLICKED.stream().noneMatch(placed::hasProperty) && placed.canSurvive(player.level(), inTheAir);
	}

	/** The item that places what the AI calls so, which can be the id of a block or of an item, or null if there is neither. Air when no item does. */
	private static Item placedAs(String id) {
		Block block = BlockSurroundings.block(id);
		if (block != null) return block.asItem();
		return Carried.item(id) instanceof BlockItem item ? item : null;
	}

	/** The id of that item. */
	static String item(String id) {
		return Carried.id(placedAs(id));
	}

	/** What a player gets there who places it anyhow. */
	static BlockState placed(WantedBlock wanted) {
		return ((BlockItem) placedAs(wanted.id())).getBlock().defaultBlockState();
	}

	static int count(LocalPlayer player, String item) {
		return Carried.count(player, Carried.item(item));
	}

	/** The id of what the player carries to place for that item, which can be one that is alike, or null. */
	static String carried(LocalPlayer player, String item) {
		return Alike.of(item).stream().filter(id -> count(player, id) > 0).findFirst().orElse(null);
	}
}
