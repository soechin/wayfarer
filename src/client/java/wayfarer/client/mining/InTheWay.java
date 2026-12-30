package wayfarer.client.mining;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.Ready;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.breaking.ToolWish;
import wayfarer.core.mining.Lode;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.NaturalBlocks;

/**
 * What may be dug because it is in the way to a vein or a tree, or to what that drops. Client thread only.
 *
 * @param wish with what the AI wants the vein or the tree to be dug
 */
record InTheWay(LocalPlayer player, Lode lode, ToolWish wish) {
	/** Whether such a block may be dug when it is in the way: a natural one or one of the same kind, but no ore that would be wasted. */
	boolean isNatural(BlockState state) {
		if (isOfLode(state)) return Tools.outcome(player, state, player.blockPosition(), wish) == ToolChoice.Outcome.DROPS;
		return NaturalDigging.isNatural(state) && NaturalDigging.outcome(player, state) == ToolChoice.Outcome.DROPS;
	}

	/** With what to dig such a block: the AI chooses only for what it wants, and the player for everything else. */
	ToolWish with(BlockState state) {
		return isOfLode(state) ? wish : ToolWish.ANY;
	}

	/** Checks whether such a block may and can be dug. */
	Ready ready(BlockPos pos) {
		return NaturalDigging.ready(player, pos, this::isNatural, with(player.level().getBlockState(pos)));
	}

	private boolean isOfLode(BlockState state) {
		return lode.has(BlockSurroundings.id(state));
	}

	/** Whether what lies on that block lies up in a tree or a huge fungus: it is a part of one, or something natural on one, such as moss. */
	boolean isInTree(Pos block) {
		return isOfTree(block) || isOfTree(block.down(1)) && isNatural(player.level().getBlockState(BlockSurroundings.at(block)));
	}

	private boolean isOfTree(Pos block) {
		String id = BlockSurroundings.id(player.level().getBlockState(BlockSurroundings.at(block)));
		return NaturalBlocks.LOGS.contains(id) || NaturalBlocks.TREES.contains(id);
	}
}
