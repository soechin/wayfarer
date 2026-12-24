package wayfarer.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.respawning.CauseOfDeath;
import wayfarer.client.respawning.DeathMessage;

/** Remembers the server's word of what killed the player. Vanilla only shows it on the death screen, which not every world has. */
@Mixin(ClientPacketListener.class)
public abstract class DeathMessageMixin {
	/** Where vanilla decides whether to open that screen: on the client thread by now, and only for the player themselves. */
	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "handlePlayerCombatKill",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;shouldShowDeathScreen()Z"))
	private void wayfarer$remember(ClientboundPlayerCombatKillPacket packet, CallbackInfo ci) {
		LocalPlayer player = Minecraft.getInstance().player;
		((CauseOfDeath) player).wayfarer$diedOf(DeathMessage.cause(packet.message(), player));
	}
}
