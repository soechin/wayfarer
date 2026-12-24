package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.damagesource.DamageSource;

/** Notices when something hurts the player. The server tells the client what it was ({@code ClientboundDamageEventPacket}). Client thread only. */
final class Harm {
	private DamageSource last;

	/** What has hurt the player before does not count. */
	Harm(LocalPlayer player) {
		last = player.getLastDamageSource();
	}

	/** What has hurt the player since this was asked last, or null. */
	DamageSource take(LocalPlayer player) {
		DamageSource before = last;
		last = player.getLastDamageSource();
		return last == before ? null : last;
	}
}
