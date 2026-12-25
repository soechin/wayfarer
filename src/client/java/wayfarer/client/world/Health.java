package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;

/** How much the player can lose before they die. Client thread only. */
public final class Health {
	private Health() {
	}

	/** Their health and their golden hearts. Vanilla: a hit takes these first ({@code Player.actuallyHurt}). */
	public static float left(LocalPlayer player) {
		return player.getHealth() + player.getAbsorptionAmount();
	}
}
