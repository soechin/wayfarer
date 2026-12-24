package wayfarer.client.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import wayfarer.client.respawning.CauseOfDeath;
import wayfarer.core.respawning.DeathCause;

/** Keeps what {@link DeathMessageMixin} finds out. */
@Mixin(LocalPlayer.class)
public abstract class CauseOfDeathMixin implements CauseOfDeath {
	@Unique
	private DeathCause wayfarer$cause;

	@Override
	public DeathCause wayfarer$causeOfDeath() {
		return wayfarer$cause;
	}

	@Override
	public void wayfarer$diedOf(DeathCause cause) {
		wayfarer$cause = cause;
	}
}
