package wayfarer.client;

import net.minecraft.client.Minecraft;
import wayfarer.core.control.Handoff;

import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/** Runs tool code on the client thread; game state is never touched from the MCP threads. */
public final class ClientThread {
	/**
	 * Design choice: reading game state takes well under one tick, so a wait this long means the client thread is stuck
	 * (loading or saving a world). Not measured: how long such stalls last in normal play. Cost: a tool call during a
	 * longer stall fails with TIMEOUT and the AI has to retry.
	 */
	public static final long TIMEOUT_MS = 5_000;

	private ClientThread() {
	}

	public static <T> T call(Supplier<T> task) throws Exception {
		Minecraft mc = Minecraft.getInstance();
		if (mc.isSameThread()) return task.get();
		try {
			return Handoff.call(mc, task, TIMEOUT_MS);
		} catch (TimeoutException _) {
			throw new TimeoutException("game did not respond (client thread busy)");
		}
	}
}
