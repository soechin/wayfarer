package wayfarer.gametest;

import net.fabricmc.fabric.impl.client.gametest.threading.ThreadingImpl;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import wayfarer.gametest.mixin.ConnectionChannel;

import java.util.List;

/** Hands over what the server and the client have sent each other, which threads of their own carry. Test thread only, which has the turn then. */
public final class Delivery {
	/** Whether the server has handled what the client sent before the tick that comes next. */
	private static boolean heard;

	private Delivery() {
	}

	/** The server hears of all that the client has sent, and handles it at once, as it does at the beginning of a tick. */
	public static void toServer() {
		heard = ThreadingImpl.serverCanAcceptTasks && carry(true);
		if (heard) ThreadingImpl.runOnServer(() -> ThreadingImpl.unsafeClientInstance.getSingleplayerServer().packetProcessor().processQueuedPackets());
	}

	/** To be asked on the server thread when a tick begins: whether what has arrived since then is from the same tick of the client, and waits for the next one. */
	public static boolean hasHeard() {
		boolean all = heard;
		heard = false;
		return all;
	}

	/** The client hears of all that the server has sent, and handles it at once. */
	public static void toClient() {
		if (carry(false)) ThreadingImpl.runOnClient(() -> ThreadingImpl.unsafeClientInstance.packetProcessor().processQueuedPackets());
	}

	/**
	 * Waits until the packets sent so far have arrived; answers whether there is a connection. Neither side sends anything meanwhile, because the test
	 * has the turn. The thread of the sender does what it was given in order, and hands the packets to that of the receiver; when both have come to
	 * an empty task, nothing is on its way any more.
	 */
	private static boolean carry(boolean toServer) {
		ClientPacketListener listener = ThreadingImpl.unsafeClientInstance.getConnection();
		if (listener == null || !ThreadingImpl.unsafeClientInstance.hasSingleplayerServer()) return false;
		List<Connection> atServer = ThreadingImpl.unsafeClientInstance.getSingleplayerServer().getConnection().getConnections();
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
