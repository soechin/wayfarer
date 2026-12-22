package wayfarer.client.nav;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import wayfarer.core.nav.Walker;

/**
 * Stands in for the keyboard while the AI walks: the player's movement comes from here, and vanilla physics does
 * the rest.
 */
final class WalkInput extends ClientInput {
	private Walker.Keys keys = Walker.Keys.NONE;
	private boolean jump;

	/** What to press from the next tick on. */
	void set(Walker.Keys keys, boolean jump) {
		this.keys = keys;
		this.jump = jump;
	}

	@Override
	public void tick() {
		boolean forward = keys == Walker.Keys.FORWARD;
		boolean back = keys == Walker.Keys.BACK;
		keyPresses = new Input(forward, back, false, false, jump, false, false);
		moveVector = new Vec2(0, forward ? 1 : back ? -1 : 0);
	}

	/**
	 * Vanilla calls this for a player with auto-jump on ({@code LocalPlayer.aiStep}). The walk decides by itself when to jump;
	 * measured: with auto-jump the player hopped over a hill of stairs.
	 */
	@Override
	public void makeJump() {
	}

	/**
	 * Vanilla uses this only to decide about sprinting ({@code LocalPlayer.aiStep}): without it a sprint ends before the
	 * player moves, and pressing forward twice in a short time, as this input does around a drop, starts none.
	 */
	@Override
	public boolean hasForwardImpulse() {
		return false;
	}
}
