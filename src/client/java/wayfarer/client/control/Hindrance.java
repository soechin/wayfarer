package wayfarer.client.control;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import wayfarer.client.world.Sight;
import wayfarer.core.result.ToolResult;

import java.util.List;

/**
 * Why the player does not do something where they stand.
 *
 * @param reply  what the AI is told
 * @param tooFar where the things are that they do not reach, when it is only that these are too far away; empty when it is something else
 */
public record Hindrance(ToolResult reply, List<BlockPos> tooFar) {
	/** For the reply about a block, or null when there is none. */
	public static Hindrance of(LocalPlayer player, BlockPos pos, ToolResult reply) {
		return reply == null ? null : new Hindrance(reply, reply.equals(Sight.tooFar(player, pos)) ? List.of(pos) : List.of());
	}
}
