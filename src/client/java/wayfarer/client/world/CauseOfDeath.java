package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.core.respawning.DeathCause;

/** What the server has said about the death of the player. Mixed into {@code LocalPlayer}, of which there is a new one after respawning. */
public interface CauseOfDeath {
	/** Null while the server has not told of a death, also when the player came into the world dead. */
	DeathCause wayfarer$causeOfDeath();

	void wayfarer$diedOf(DeathCause cause);

	/**
	 * Whether this player has died, also when there is a new one by now. Vanilla: the server tells of a death at once ({@code ServerPlayer.die}), but that no health
	 * is left only in its next tick ({@code ServerPlayer.doTick}). In a world without a death screen, the player can be back before that, and then it never does.
	 */
	static boolean hasDied(LocalPlayer player) {
		return player.isDeadOrDying() || ((CauseOfDeath) player).wayfarer$causeOfDeath() != null;
	}
}
