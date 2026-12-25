package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import wayfarer.core.control.Afloat;

/** Stands in for the keyboard while the AI does something for which the player does not move. In deep water it keeps them at the surface. */
public final class RestInput extends ClientInput {
	/** Vanilla: a player who holds jump rises in water ({@code LivingEntity.jumpInLiquid}). */
	private static final Input JUMP = new Input(false, false, false, false, true, false, false);

	/** Whether a player who presses nothing would sink. */
	static boolean sinks(LocalPlayer player) {
		return Afloat.pressesJump(player.isInWater(), player.onGround(), player.isUnderWater(), player.isPassenger(), player.getAbilities().flying);
	}

	@Override
	public void tick() {
		keyPresses = sinks(Minecraft.getInstance().player) ? JUMP : Input.EMPTY;
	}
}
