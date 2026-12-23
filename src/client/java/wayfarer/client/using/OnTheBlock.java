package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import wayfarer.client.control.SneakInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.Sight;
import wayfarer.core.result.ToolResult;

/** What an item does to the block that is in the place, whichever side of it the player clicks on. Client thread only. */
interface OnTheBlock extends Use {
	/** Why the item does nothing to the block at {@code pos}, or null. */
	ToolResult refusal(LocalPlayer player, BlockPos pos);

	@Override
	default Aim aim(LocalPlayer player, BlockPos pos) {
		Sight sight = Sight.of(player, SneakInput.eyes(player), pos);
		ToolResult obstacle = sight.obstacle(player, pos);
		if (obstacle != null) return Aim.no(obstacle);
		ToolResult refused = refusal(player, pos);
		if (refused != null) return Aim.no(refused);
		return sight.aim() == null ? Aim.no(Sight.tooFar(player, pos)) : new Aim(sight.aim(), null);
	}

	@Override
	default boolean press(LocalPlayer player, BlockPos pos) {
		BlockHitResult met = Sight.met(player, ClipContext.Fluid.NONE);
		if (met.getType() != HitResult.Type.BLOCK || !met.getBlockPos().equals(pos)) return false;
		((UseKey) Minecraft.getInstance()).wayfarer$use(pos, met.getDirection());
		return true;
	}
}
