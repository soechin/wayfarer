package wayfarer.gametest.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.network.PacketProcessor;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import wayfarer.gametest.Delivery;

/**
 * Lets the server handle in a tick only what the client has sent before it. The test framework runs the ticks of both at the same time, so a server that began its
 * tick late, as on a busy computer, heard already of what the client did in the same one. Then that came a tick early, and scenes in which the order matters failed.
 */
@SuppressWarnings("unused") // Mixin calls the handler
@Mixin(MinecraftServer.class)
public abstract class PacketsInTurn {
	@WrapWithCondition(method = "processPacketsAndTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/PacketProcessor;processQueuedPackets()V"))
	private boolean wayfarer$hears(PacketProcessor arrived) {
		return !Delivery.hasHeard();
	}
}
