package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.Ready;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.NaturalBlocks;

import java.util.function.Predicate;

/** Digging blocks that nobody has asked for, because they are in the way: only what the world itself makes. Client thread only. */
public final class NaturalDigging {
	private NaturalDigging() {
	}

	/** Whether the block is one of the {@link NaturalBlocks}. */
	public static boolean isNatural(BlockState state) {
		return NaturalBlocks.ALL.contains(BlockSurroundings.id(state));
	}

	/**
	 * Checks whether a natural block may and can be dug. It has to stay when a player may have put something on it, such as a torch or a door.
	 *
	 * @param natural what counts as natural
	 */
	public static Ready ready(LocalPlayer player, BlockPos pos, Predicate<BlockState> natural) {
		return BlockSurroundings.goesWith(player.level(), pos).stream().filter(at -> !natural.test(player.level().getBlockState(at))).findFirst()
			.map(at -> Ready.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, BlockSurroundings.name(player.level(), at) + " would come off or down with it")))
			.orElseGet(() -> Breaking.ready(player, pos, false));
	}
}
