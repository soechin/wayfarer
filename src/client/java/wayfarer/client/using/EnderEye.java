package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.TargetRules;

/** Puts an eye into the frame of an end portal. The twelfth opens it. */
record EnderEye() implements OnTheBlock {
	@Override
	public ToolResult refusal(LocalPlayer player, BlockPos pos) {
		BlockState state = player.level().getBlockState(pos);
		return TargetRules.enderEye(BlockSurroundings.name(player.level(), pos), state.is(Blocks.END_PORTAL_FRAME),
			state.getValueOrElse(EndPortalFrameBlock.HAS_EYE, false));
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Result result) {
		reply.put("now", BlockSurroundings.described(result.now())).put("opened", opened(player, result) ? "end_portal" : null)
			.put("left", Carried.count(player, Items.ENDER_EYE));
	}

	/** Whether the portal is open. Vanilla ({@code EndPortalFrameBlock.getOrCreatePortalShape}): a frame that is part of one faces into it. */
	private static boolean opened(LocalPlayer player, Result result) {
		return player.level().getBlockState(result.pos().relative(result.now().getValue(EndPortalFrameBlock.FACING))).is(Blocks.END_PORTAL);
	}
}
