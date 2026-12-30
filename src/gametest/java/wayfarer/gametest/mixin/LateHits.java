package wayfarer.gametest.mixin;

import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.gametest.SlowServer;

/** Lets a test decide when the server hears that the player hits a block, which otherwise is always the next tick. */
@SuppressWarnings("unused") // Mixin calls the handler
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class LateHits {
	@Shadow
	public ServerPlayer player;

	@Shadow
	public abstract void handlePlayerAction(ServerboundPlayerActionPacket packet);

	/** Vanilla calls this on the network thread first, only to hand it over to the server thread ({@code PacketUtils.ensureRunningOnSameThread}). */
	@Inject(method = "handlePlayerAction", at = @At("HEAD"), cancellable = true)
	private void wayfarer$hold(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
		if (player.level().getServer().isSameThread() && SlowServer.takesHit(() -> handlePlayerAction(packet))) ci.cancel();
	}
}
