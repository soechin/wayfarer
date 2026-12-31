package wayfarer.client.tools;

import net.minecraft.SharedConstants;
import wayfarer.client.ClientThread;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.going.Approaching;
import wayfarer.client.nav.Landing;
import wayfarer.core.control.Handoff;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Future;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

/** How a tool starts an action of the player and waits for its end on the MCP thread. */
final class ActionCall {
	/**
	 * Design choice: how long to wait for an action to end that was given up. In a singleplayer game that a menu has paused, it ends with the next client
	 * tick, although it does not go on. Cost: an action that would have ended in the last second before that is given up.
	 */
	private static final long ENDS_MS = 1_000;

	private ActionCall() {
	}

	/**
	 * Starts the action on the client thread and answers its reply when it ends.
	 *
	 * @param doing     what the player is doing, such as {@code walking}, for the error when the game stops running
	 * @param cancelled completes when the AI cancels the call, which ends the action
	 * @param start     starts the action with what {@link PlayerControl#start} needs to know when to end it
	 */
	static ToolResult run(String doing, CompletionStage<Void> cancelled, Function<Future<?>, PlayerControl.Started> start) throws Exception {
		return run(doing, ErrorCode.TIMEOUT.hint(), cancelled, start);
	}

	/**
	 * The same for an action that must not simply be called again when it has begun and the game stops running.
	 *
	 * @param next the next step then
	 */
	static ToolResult run(String doing, String next, CompletionStage<Void> cancelled, Function<Future<?>, PlayerControl.Started> start) throws Exception {
		// Done when the AI cancels the call, and also when this thread gives up waiting.
		CompletableFuture<Void> stop = cancelled.toCompletableFuture().copy();
		PlayerControl.Started started = ClientThread.call(() -> start.apply(stop));
		if (started.answer() != null) return started.answer();
		// Derived: the action ends within maxTicks game ticks, plus the same allowance for a busy client thread as any
		// other call. Cost: in a world that is slowed down with /tick rate the ticks are longer (vanilla: Minecraft.getTickTargetMillis),
		// so a long action is given up there although the game runs.
		int ticks = started.maxTicks().getAsInt();
		long waitMs = (long) ticks * SharedConstants.MILLIS_PER_TICK + ClientThread.TIMEOUT_MS - ENDS_MS;
		while (true) {
			try {
				return Handoff.await(started.done(), waitMs);
			} catch (TimeoutException _) {
				int most = started.maxTicks().getAsInt();
				if (most == ticks) {
					stop.complete(null);
					return stopped("the game stopped running while " + doing, next, started.done());
				}
				waitMs = (long) (most - ticks) * SharedConstants.MILLIS_PER_TICK;
				ticks = most;
			}
		}
	}

	/** The error when the action did not end in time, with what it says of what it has done when it hears that nobody waits any more. */
	private static ToolResult stopped(String why, String next, Future<ToolResult> done) throws Exception {
		try {
			ToolResult end = Handoff.await(done, ENDS_MS);
			return end.ok() ? end : ToolResult.error(ErrorCode.TIMEOUT, why + "; " + end.reason(), next);
		} catch (TimeoutException _) {
			return ToolResult.error(ErrorCode.TIMEOUT, why, next);
		}
	}

	/** Like {@link #run}, for an action that starts a {@link Landing} instead when the player is in the air: once they are down it is started again. */
	static ToolResult runOnceDown(String doing, CompletionStage<Void> cancelled, Function<Future<?>, PlayerControl.Started> start) throws Exception {
		ToolResult reply;
		do {
			reply = run(doing, cancelled, start);
		} while (Landing.isDown(reply));
		return reply;
	}

	/**
	 * Like {@link #run}, for something that the player has to reach: when they do not from where they stand, but do from another place near, they walk there, and it
	 * is started again.
	 */
	static ToolResult runInReach(PlayerControl control, String doing, CompletionStage<Void> cancelled, Function<Future<?>, PlayerControl.Started> start)
			throws Exception {
		return runInReach(control, doing, ErrorCode.TIMEOUT.hint(), cancelled, start);
	}

	/** The same with the next step for when the game stops running, see {@link #run(String, String, CompletionStage, Function)}. */
	static ToolResult runInReach(PlayerControl control, String doing, String next, CompletionStage<Void> cancelled, Function<Future<?>, PlayerControl.Started> start)
			throws Exception {
		Approaching approaching = new Approaching(control, start);
		ToolResult reply;
		do {
			reply = run(doing, next, cancelled, approaching::start);
		} while (Approaching.goesOn(reply));
		return reply;
	}
}
