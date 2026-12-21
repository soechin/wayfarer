package wayfarer.client.nav;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

/**
 * Stands in for the keyboard while the AI walks: the player's movement comes from here, and vanilla physics does
 * the rest.
 */
final class WalkInput extends ClientInput {
	private boolean forward;
	private boolean jump;

	/** What to press from the next tick on. */
	void set(boolean forward, boolean jump) {
		this.forward = forward;
		this.jump = jump;
	}

	@Override
	public void tick() {
		keyPresses = new Input(forward, false, false, false, jump, false, false);
		moveVector = new Vec2(0, forward ? 1 : 0);
	}
}
