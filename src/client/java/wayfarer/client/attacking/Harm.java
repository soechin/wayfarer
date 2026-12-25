package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.damagesource.DamageSource;
import wayfarer.client.world.Health;
import wayfarer.core.attacking.Hurt;

/** Notices when something hurts the player. The server tells the client what it was ({@code ClientboundDamageEventPacket}). Client thread only. */
final class Harm {
	private DamageSource last;
	private float left;
	/** What the last hit has cost. */
	private double cost;

	/** What has hurt the player before does not count. */
	Harm(LocalPlayer player) {
		last = player.getLastDamageSource();
		left = Health.left(player);
	}

	/** What has hurt the player since this was asked last, or null. To be called in every tick. */
	DamageSource take(LocalPlayer player) {
		if (Health.left(player) < left) cost = left - Health.left(player);
		left = Health.left(player);
		DamageSource before = last;
		last = player.getLastDamageSource();
		return last == before ? null : last;
	}

	/** The last hit, as far as it still matters for the next one. */
	Hurt hurt(LocalPlayer player) {
		int covers = player.hurtTime - Shield.SEEN_LATE;
		return covers > 0 ? new Hurt(covers, cost) : Hurt.NOT;
	}
}
