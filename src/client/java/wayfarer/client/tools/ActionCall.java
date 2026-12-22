package wayfarer.client.tools;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import wayfarer.client.ClientThread;
import wayfarer.client.control.PlayerControl;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/** How a tool starts an action of the player and waits for its end on the MCP thread. */
final class ActionCall {
	private ActionCall() {
	}

	/**
	 * Starts the action on the client thread and answers its reply when it ends.
	 *
	 * @param doing     what the player is doing, such as {@code walking}, for the error when the game stops running
	 * @param cancelled completes when the AI cancels the call, which ends the action
	 */
	static ToolResult run(PlayerControl control, String doing, CompletionStage<Void> cancelled, Supplier<PlayerControl.Started> start)
		throws Exception {
		PlayerControl.Started started = ClientThread.call(start);
		if (started.answer() != null) return started.answer();
		cancelled.thenRun(() -> cancel(control, started));
		// Derived: the action ends within maxTicks game ticks, plus the same allowance for a busy client thread as any
		// other call.
		long waitMs = (long) started.maxTicks() * SharedConstants.MILLIS_PER_TICK + ClientThread.TIMEOUT_MS;
		try {
			return started.done().get(waitMs, TimeUnit.MILLISECONDS);
		} catch (TimeoutException _) {
			cancel(control, started);
			throw new TimeoutException("the game stopped running while " + doing);
		}
	}

	private static void cancel(PlayerControl control, PlayerControl.Started started) {
		Minecraft.getInstance().execute(() -> control.cancel(started.done()));
	}
}
