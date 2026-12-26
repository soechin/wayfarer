package wayfarer.client.mining;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Tools;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.mining.Lode;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.NaturalBlocks;

/** What may be dug because it is in the way to a vein or a tree, or to what that drops. Client thread only. */
record InTheWay(LocalPlayer player, Lode lode) {
	/** Whether such a block may be dug when it is in the way: a natural one or one of the same kind, but no ore that would be wasted. */
	boolean isNatural(BlockState state) {
		String id = BlockSurroundings.id(state);
		return (lode.has(id) || NaturalDigging.isNatural(state))
			&& (Lode.of(id) == null || Tools.outcome(player, state, player.blockPosition()) == ToolChoice.Outcome.DROPS);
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
