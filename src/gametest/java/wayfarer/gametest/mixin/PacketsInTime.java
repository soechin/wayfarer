package wayfarer.gametest.mixin;

import net.fabricmc.fabric.impl.client.gametest.threading.ThreadingImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Lets what the server and the client send arrive before the next tick, so that it takes the same number of ticks every time. The test framework makes
 * the two take turns, but threads of their own carry the packets. At normal speed they have most of 50 ms for that. With ticks of a millisecond or two
 * on a busy computer, a packet now and then came a tick late, and scenes in which the order matters failed.
 */
@SuppressWarnings("unused") // Mixin calls the handlers
@Mixin(ThreadingImpl.class)
public abstract class PacketsInTime {
	@Shadow
	public static Minecraft unsafeClientInstance;

	/** Before a tick: the server hears of all that the client has sent. It handles that when the tick begins. */
	@Inject(method = "runTick", at = @At("HEAD"))
	private static void wayfarer$tellServer(CallbackInfo ci) {
		wayfarer$carry(true);
	}

	/** After a tick: the client hears of all that the server has sent, and handles it before the test looks. */
	@Inject(method = "runTick", at = @At("RETURN"))
	private static void wayfarer$tellClient(CallbackInfo ci) {
		if (wayfarer$carry(false)) ThreadingImpl.runOnClient(() -> unsafeClientInstance.packetProcessor().processQueuedPackets());
	}

	/**
	 * Waits until the packets sent so far have arrived; answers whether there is a connection. Neither side sends anything meanwhile, because the test
	 * has the turn. The thread of the sender does what it was given in order, and hands the packets to that of the receiver; when both have come to
	 * an empty task, nothing is on its way any more.
	 */
	@Unique
	private static boolean wayfarer$carry(boolean toServer) {
		ClientPacketListener listener = unsafeClientInstance.getConnection();
		if (listener == null || !unsafeClientInstance.hasSingleplayerServer()) return false;
		List<Connection> atServer = unsafeClientInstance.getSingleplayerServer().getConnection().getConnections();
		if (atServer.isEmpty()) return false;
		Connection client = listener.getConnection();
		Connection server = atServer.getFirst();
		for (Connection side : toServer ? List.of(client, server) : List.of(server, client)) {
			((ConnectionChannel) side).wayfarer$channel().eventLoop().submit(() -> {
			}).syncUninterruptibly();
		}
		return true;
	}
}
