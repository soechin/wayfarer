package wayfarer.client.placing;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;

/**
 * Stands in for the keyboard while the AI places a block: the player stands still and sneaks. Vanilla: a click of a sneaking
 * player places the block, and does not open the chest or door it is placed against
 * ({@code MultiPlayerGameMode.performUseItemOn}).
 */
final class SneakInput extends ClientInput {
	/**
	 * Derived: a click comes before the player's own changes in a tick, and these reach the server at its end
	 * ({@code LocalPlayer.sendChanges}). So in the first tick the player starts to sneak, which lowers the eyes, in the second
	 * they look at the block from there, and from the third on the server knows both.
	 */
	private static final int TICKS_TO_AIM = 2;

	private int ticks;

	/** Whether the server knows that the player sneaks and where they look. */
	boolean aimed() {
		return ticks >= TICKS_TO_AIM;
	}

	@Override
	public void tick() {
		keyPresses = new Input(false, false, false, false, false, true, false);
		ticks++;
	}
}
