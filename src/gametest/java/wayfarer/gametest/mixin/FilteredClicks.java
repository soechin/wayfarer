package wayfarer.gametest.mixin;

import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.gametest.SlowServer;

/** Lets a test decide when the server hears of a click into a menu, which otherwise is always the next tick, and what comes just before it closes one. */
@SuppressWarnings("unused") // Mixin calls the handlers
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class FilteredClicks {
	@Shadow
	public ServerPlayer player;

	@Shadow
	public abstract void handleContainerClick(ServerboundContainerClickPacket packet);

	/** Vanilla calls this on the network thread first, only to hand it over to the server thread ({@code PacketUtils.ensureRunningOnSameThread}). */
	@Inject(method = "handleContainerClick", at = @At("HEAD"), cancellable = true)
	private void wayfarer$filter(ServerboundContainerClickPacket packet, CallbackInfo ci) {
		if (player.level().getServer().isSameThread() && SlowServer.takes(player, packet.slotNum(), () -> handleContainerClick(packet))) ci.cancel();
	}

	@Inject(method = "handleContainerClose", at = @At("HEAD"))
	private void wayfarer$beforeClosing(ServerboundContainerClosePacket packet, CallbackInfo ci) {
		if (player.level().getServer().isSameThread()) SlowServer.closes(player);
	}
}
