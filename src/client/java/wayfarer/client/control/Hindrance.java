package wayfarer.client.control;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import wayfarer.client.world.Sight;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

/**
 * Why the player does not do something where they stand.
 *
 * @param reply  what the AI is told
 * @param at     where the things are, of which one is enough, when that can be different from another place; empty when it does not depend on where they stand
 * @param tooFar whether it is that these are too far away, rather than that something is in front of them, for example
 */
public record Hindrance(ToolResult reply, List<BlockPos> at, boolean tooFar) {
	/** For what is the same wherever they stand. */
	public static Hindrance anywhere(ToolResult reply) {
		return new Hindrance(reply, List.of(), false);
	}

	/**
	 * For the reply about a block, or null when there is none.
	 *
	 * @param there whether what they want is there, as far as the game knows
	 */
	public static Hindrance of(LocalPlayer player, BlockPos pos, boolean there, ToolResult reply) {
		if (reply == null) return null;
		boolean tooFar = reply.equals(Sight.tooFar(player, pos));
		return tooFar || there && reply.code() == ErrorCode.CANNOT_REACH ? new Hindrance(reply, List.of(pos), tooFar) : anywhere(reply);
	}
}
