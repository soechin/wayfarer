package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.ClientInput;
import wayfarer.client.control.Action;
import wayfarer.client.control.PlayerControl;
import wayfarer.core.control.Control;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A bug in an action ends that action and gives the keyboard back; the player's game goes on. A cancelled action does nothing
 * more.
 */
public class PlayerControlGameTest implements FabricClientGameTest {
	/** An action that fails in its first tick. */
	private record Broken(ClientInput input) implements Action {
		@Override
		public String doing() {
			return "failing";
		}

		@Override
		public int maxTicks() {
			return 1;
		}

		@Override
		public ToolResult tick() {
			throw new IllegalStateException("a bug");
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			throw new AssertionError("nothing interrupts it, but was " + why);
		}
	}

	/** An action that never ends by itself, and counts its ticks. */
	private record Endless(ClientInput input, AtomicInteger ticks) implements Action {
		Endless() {
			this(new ClientInput(), new AtomicInteger());
		}

		@Override
		public String doing() {
			return "waiting";
		}

		@Override
		public int maxTicks() {
			return Integer.MAX_VALUE;
		}

		@Override
		public ToolResult tick() {
			ticks.incrementAndGet();
			return null;
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			return ToolResult.ok(why.name());
		}
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		try (TestSingleplayerContext _ = ctx.worldBuilder().create()) {
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround());
			PlayerControl control = ctx.computeOnClient(_ -> new PlayerControl(new Control()));
			var done = ctx.computeOnClient(mc -> control.start(mc.player, new Broken(new ClientInput()), new CompletableFuture<>()).done());
			ctx.waitTicks(2);
			if (!done.isCompletedExceptionally()) throw new AssertionError("the caller should get the exception of a broken action");
			GotoDriver.checkKeyboard(ctx, "after a broken action");
			ToolResult unavailable = ctx.computeOnClient(_ -> control.unavailable());
			if (unavailable != null) throw new AssertionError("the next action should be able to start, but: " + unavailable.text());
			doesNothingOnceCancelled(ctx, control);
		}
	}

	/** The call is cancelled on another thread, so that can come at any time: here before the start, and before the first tick. */
	private static void doesNothingOnceCancelled(ClientGameTestContext ctx, PlayerControl control) {
		Endless late = new Endless();
		ToolResult answer = ctx.computeOnClient(mc -> control.start(mc.player, late, CompletableFuture.completedFuture(null)).answer());
		checkCancelled(answer, late, "before the start");
		GotoDriver.checkKeyboard(ctx, "after a start that was cancelled");

		Endless started = new Endless();
		var cancelled = new CompletableFuture<Void>();
		var done = ctx.computeOnClient(mc -> control.start(mc.player, started, cancelled).done());
		cancelled.complete(null);
		ctx.waitTick();
		checkCancelled(done.getNow(null), started, "before the first tick");
		GotoDriver.checkKeyboard(ctx, "after cancelling");

		var replaced = new CompletableFuture<Void>();
		ToolResult unavailable = ctx.computeOnClient(mc -> {
			control.start(mc.player, new Endless(), replaced);
			replaced.complete(null);
			return control.unavailable();
		});
		if (unavailable != null) throw new AssertionError("the next action should not have to wait for a tick, but: " + unavailable.text());
	}

	private static void checkCancelled(ToolResult answer, Endless action, String when) {
		if (answer == null || !answer.text().equals("CANCELLED")) throw new AssertionError("cancelled " + when + ", but the answer was " + answer);
		if (action.ticks().get() != 0) throw new AssertionError("cancelled " + when + ", but it ran for " + action.ticks() + " ticks");
	}
}
