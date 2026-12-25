package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.Blocks;
import wayfarer.core.control.Afloat;

/** Stands in for the keyboard while the AI does something for which the player does not move. In deep water or lava it keeps them at the surface. */
public final class RestInput extends ClientInput {
	/** Vanilla: a player who holds jump rises in water and lava ({@code LivingEntity.jumpInLiquid}). */
	private static final Input JUMP = new Input(false, false, false, false, true, false, false);

	/** Whether a player who presses nothing would sink. */
	static boolean sinks(LocalPlayer player) {
		boolean eyesInLava = player.level().getBlockState(BlockPos.containing(player.getEyePosition())).is(Blocks.LAVA);
		return Afloat.pressesJump(player.isInWater() || player.isInLava(), player.onGround(), player.isUnderWater() || eyesInLava,
			player.isPassenger(), player.getAbilities().flying);
	}

	@Override
	public void tick() {
		keyPresses = sinks(Minecraft.getInstance().player) ? JUMP : Input.EMPTY;
	}
}
