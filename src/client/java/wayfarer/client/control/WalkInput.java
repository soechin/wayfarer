package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import wayfarer.core.nav.Keys;

/**
 * Stands in for the keyboard while the AI walks: the player's movement comes from here, and vanilla physics does
 * the rest. In deep water, a player who stands still in a fight stays at the surface.
 */
public final class WalkInput extends ClientInput {
	private Keys keys = Keys.NONE;
	private boolean jump;
	private boolean sprint;
	private boolean sneak;

	/** What to press from the next tick on. */
	public void set(Keys keys, boolean jump, boolean sprint) {
		this.keys = keys;
		this.jump = jump;
		this.sprint = sprint;
		sneak = false;
	}

	/** The same with sneak, which takes a player down in water and through scaffolding, and holds them on a ladder. */
	public void sneak(Keys keys, boolean jump) {
		set(keys, jump, false);
		sneak = true;
	}

	@Override
	public void tick() {
		keyPresses = new Input(keys.ahead() > 0, keys.ahead() < 0, keys.left() > 0, keys.left() < 0,
			jump || !sneak && keys == Keys.NONE && RestInput.sinks(Minecraft.getInstance().player), sneak, sprint);
		moveVector = new Vec2(keys.left(), keys.ahead()).normalized();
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
		return sprint;
	}
}
