package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.Ready;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.breaking.ToolWish;
import wayfarer.core.mining.Lode;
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

	/** What comes of digging a natural block with the best tool that the player carries. Only ore and logs are too good to be wasted, so anything else will do. */
	public static ToolChoice.Outcome outcome(LocalPlayer player, BlockState state) {
		return Lode.of(BlockSurroundings.id(state)) == null ? ToolChoice.Outcome.DROPS : Tools.outcome(player, state, player.blockPosition());
	}

	/**
	 * Why a natural block has to stay wherever the player stands, or null: a player may have put something on it, such as a torch or a door.
	 *
	 * @param natural what counts as natural
	 */
	public static String carries(LocalPlayer player, BlockPos pos, Predicate<BlockState> natural) {
		BlockPos stays = staysWith(player, pos, natural);
		return stays == null ? null : BlockSurroundings.name(player.level(), stays) + NaturalBlocks.GOES_WITH_IT;
	}

	/** What would come off or down with the block but is not natural, so that the block has to stay, or null. */
	public static BlockPos staysWith(LocalPlayer player, BlockPos pos, Predicate<BlockState> natural) {
		return BlockSurroundings.goesWith(player.level(), pos).stream().filter(at -> !natural.test(player.level().getBlockState(at))).findFirst().orElse(null);
	}

	/** Checks whether a natural block may and can be dug, see {@link #carries}. */
	public static Ready ready(LocalPlayer player, BlockPos pos, Predicate<BlockState> natural) {
		return ready(player, pos, natural, ToolWish.ANY);
	}

	/** The same with a tool as the AI wants it. */
	public static Ready ready(LocalPlayer player, BlockPos pos, Predicate<BlockState> natural, ToolWish wish) {
		String carries = carries(player, pos, natural);
		return carries == null ? Breaking.ready(player, pos, wish) : Ready.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, carries));
	}
}
