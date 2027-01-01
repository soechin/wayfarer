package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Input;
import wayfarer.client.ClientThread;
import wayfarer.client.control.Action;
import wayfarer.client.control.Aside;
import wayfarer.client.control.OffHand;
import wayfarer.client.control.PlayerControl;
import wayfarer.core.control.Control;
import wayfarer.core.hud.Phrase;
import wayfarer.core.others.OthersNews;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * What holds for every action, whatever the tool: a bug ends the action and gives the keyboard back, and the player's game goes
 * on. An action also ends when it is cancelled, when the player changes dimension or leaves the world, and when the game stands
 * still for too long. Only one that outlasts death goes on when the player dies and comes back, but pausing ends it as well.
 */
public class PlayerControlGameTest implements FabricClientGameTest {
	private static final ToolResult CANCELLED = ToolResult.error(ErrorCode.NOT_BROKEN, "the call was cancelled while waiting");

	/** An action that fails in its first tick. */
	private record Broken(ClientInput input) implements Action {
		@Override
		public String doing() {
			return "failing";
		}

		@Override
		public Phrase title() {
			return new Phrase(doing());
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
	private record Endless(ClientInput input, AtomicInteger ticks, boolean outlastsDeath) implements Action {
		Endless() {
			this(new ClientInput(), new AtomicInteger(), false);
		}

		@Override
		public String doing() {
			return "waiting";
		}

		@Override
		public Phrase title() {
			return new Phrase(doing());
		}

		@Override
		public int maxTicks() {
			return Integer.MAX_VALUE;
		}

		@Override
		public boolean outlasts(Interruption why) {
			return outlastsDeath && (why == Interruption.DIED || why == Interruption.RESPAWNED);
		}

		@Override
		public ToolResult tick() {
			ticks.incrementAndGet();
			return null;
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			return why.reply(doing(), ErrorCode.NOT_BROKEN);
		}
	}

	/** An action that never ends by itself, and takes another input in every tick. */
	private static final class Changing implements Action {
		private ClientInput input = new ClientInput();

		@Override
		public String doing() {
			return "waiting";
		}

		@Override
		public Phrase title() {
			return new Phrase(doing());
		}

		@Override
		public ClientInput input() {
			return input;
		}

		@Override
		public int maxTicks() {
			return Integer.MAX_VALUE;
		}

		@Override
		public ToolResult tick() {
			input = new ClientInput();
			return null;
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			return why.reply(doing(), ErrorCode.NOT_BROKEN);
		}
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		Control pause = new Control();
		AtomicBoolean aside = new AtomicBoolean();
		PlayerControl control = new PlayerControl(pause, List.of((_, _) -> aside.get() ? Aside.Taken.STANDING : Aside.Taken.NO), List.of(), List.of(), new OffHand(_ -> false), new OthersNews());
		// A listener cannot be taken away again, and this control must not play on beside the real one in the scenarios that follow.
		AtomicBoolean over = new AtomicBoolean();
		ctx.runOnClient(_ -> ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (!over.get()) control.tick(mc);
		}));
		CompletableFuture<ToolResult> left;
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround());
			aBugEndsOnlyTheAction(ctx, control);
			doesNothingOnceCancelled(ctx, control);
			stopsWhenCancelled(ctx, control);
			changesItsInputOnTheWay(ctx, control);
			waitsForAnAside(ctx, control, aside);
			givesUpWhenTheGameStandsStill(ctx, mcp);
			goesOnWhenItOutlastsDeath(ctx, world.getServer(), control, pause);
			endsWhenThePlayerChangesDimension(ctx, world.getServer(), control);
			left = start(ctx, control, new Endless(), new CompletableFuture<>());
		}
		ctx.waitTick();
		expect(ToolResult.error(ErrorCode.NOT_IN_WORLD, "left the world while waiting"), left.getNow(null), "after leaving the world");
		over.set(true);
	}

	private static void aBugEndsOnlyTheAction(ClientGameTestContext ctx, PlayerControl control) {
		var done = start(ctx, control, new Broken(new ClientInput()), new CompletableFuture<>());
		ctx.waitTicks(2);
		if (!done.isCompletedExceptionally()) throw new AssertionError("the caller should get the exception of a broken action");
		GotoDriver.checkKeyboard(ctx, "after a broken action");
		ToolResult unavailable = ctx.computeOnClient(_ -> control.unavailable());
		if (unavailable != null) throw new AssertionError("the next action should be able to start, but: " + unavailable.text());
	}

	/** The call is cancelled on another thread, so that can come at any time: here before the start, and before the first tick. */
	private static void doesNothingOnceCancelled(ClientGameTestContext ctx, PlayerControl control) {
		Endless late = new Endless();
		ToolResult answer = ctx.computeOnClient(mc -> control.start(mc.player, late, CompletableFuture.completedFuture(null)).answer());
		expect(CANCELLED, answer, "cancelled before the start");
		expectTicks(0, late, "cancelled before the start");
		GotoDriver.checkKeyboard(ctx, "after a start that was cancelled");

		Endless started = new Endless();
		var cancelled = new CompletableFuture<Void>();
		var done = start(ctx, control, started, cancelled);
		cancelled.complete(null);
		ctx.waitTick();
		expect(CANCELLED, done.getNow(null), "cancelled before the first tick");
		expectTicks(0, started, "cancelled before the first tick");
		GotoDriver.checkKeyboard(ctx, "after cancelling");

		var replaced = new CompletableFuture<Void>();
		ToolResult unavailable = ctx.computeOnClient(mc -> {
			control.start(mc.player, new Endless(), replaced);
			replaced.complete(null);
			return control.unavailable();
		});
		if (unavailable != null) throw new AssertionError("the next action should not have to wait for a tick, but: " + unavailable.text());
	}

	private static void stopsWhenCancelled(ClientGameTestContext ctx, PlayerControl control) {
		Endless running = new Endless();
		var cancelled = new CompletableFuture<Void>();
		var done = start(ctx, control, running, cancelled);
		ctx.waitTicks(3);
		int before = running.ticks().get();
		if (before == 0) throw new AssertionError("the action should be running");
		cancelled.complete(null);
		ctx.waitTicks(2);
		expect(CANCELLED, done.getNow(null), "cancelled while it runs");
		expectTicks(before, running, "cancelled while it runs");
		GotoDriver.checkKeyboard(ctx, "after cancelling a running action");
	}

	private static void changesItsInputOnTheWay(ClientGameTestContext ctx, PlayerControl control) {
		Changing action = new Changing();
		ClientInput first = action.input();
		var cancelled = new CompletableFuture<Void>();
		start(ctx, control, action, cancelled);
		ctx.waitTicks(2);
		if (action.input() == first) throw new AssertionError("the action should be running");
		if (!ctx.computeOnClient(mc -> mc.player.input == action.input())) throw new AssertionError("the player should have the action's new input");
		cancelled.complete(null);
		ctx.waitTick();
		GotoDriver.checkKeyboard(ctx, "after an action that changed its input");
	}

	/** The action gets no ticks and no keys meanwhile, but the player goes on sneaking. It can also be cancelled then, before or after the next tick. */
	private static void waitsForAnAside(ClientGameTestContext ctx, PlayerControl control, AtomicBoolean aside) {
		for (boolean sneaks : new boolean[] {false, true}) {
			for (boolean betweenTicks : new boolean[] {false, true}) {
				ClientInput input = new ClientInput();
				input.keyPresses = new Input(true, false, false, false, false, sneaks, true);
				Endless action = new Endless(input, new AtomicInteger(), false);
				var cancelled = new CompletableFuture<Void>();
				var done = start(ctx, control, action, cancelled);
				ctx.waitTicks(2);
				aside.set(true);
				int before = action.ticks().get();
				ctx.waitTicks(3);
				expectTicks(before, action, "while an aside takes the player");
				Input keys = ctx.computeOnClient(mc -> mc.player.input.keyPresses);
				if (!keys.equals(new Input(false, false, false, false, false, sneaks, false))) throw new AssertionError("they should press nothing else, but: " + keys);
				aside.set(false);
				ctx.waitTicks(2);
				if (action.ticks().get() == before) throw new AssertionError("the action should go on after the aside");
				if (!ctx.computeOnClient(mc -> mc.player.input == input)) throw new AssertionError("the player should have the action's input again");
				aside.set(true);
				ctx.waitTick();
				cancelled.complete(null);
				if (betweenTicks) ctx.runOnClient(_ -> control.unavailable());
				else ctx.waitTick();
				expect(CANCELLED, done.getNow(null), "cancelled during an aside");
				GotoDriver.checkKeyboard(ctx, "after cancelling during an aside");
				aside.set(false);
			}
		}
	}

	/** Waits in real time for as long as a walk of one block may last, plus {@link ClientThread#TIMEOUT_MS}. */
	private static void givesUpWhenTheGameStandsStill(ClientGameTestContext ctx, McpTestClient mcp) {
		BlockPos beside = ctx.computeOnClient(mc -> mc.player.blockPosition().east());
		var walk = mcp.send("goto", BlockScene.target(beside));
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		var status = mcp.send("get_status", new JsonObject());
		// The game does not go on while the test waits here instead of for ticks.
		CompletableFuture.allOf(walk, status).join();
		expect(ToolResult.error(ErrorCode.TIMEOUT, "game did not respond (client thread busy)"), mcp.await(ctx, "get_status", status),
			"a look at the game");
		expect(ToolResult.error(ErrorCode.TIMEOUT, "the game stopped running while walking"), mcp.await(ctx, "goto", walk), "a walk");
		ctx.waitTick();
		GotoDriver.checkKeyboard(ctx, "after a walk that nobody waits for any more");
	}

	private static void goesOnWhenItOutlastsDeath(ClientGameTestContext ctx, TestServerContext server, PlayerControl control, Control pause) {
		Endless paused = new Endless(new ClientInput(), new AtomicInteger(), true);
		var ended = start(ctx, control, paused, new CompletableFuture<>());
		server.runCommand("kill @a");
		ctx.waitFor(mc -> mc.player.isDeadOrDying());
		expectGoingOn(ctx, control, paused, "while the player is dead");
		pause.togglePause();
		ctx.waitTick();
		expect(ToolResult.error(ErrorCode.PAUSED, "the user paused you while waiting"), ended.getNow(null), "paused while the player is dead");
		pause.togglePause();

		Endless running = new Endless(new ClientInput(), new AtomicInteger(), true);
		var cancelled = new CompletableFuture<Void>();
		var done = start(ctx, control, running, cancelled);
		ctx.runOnClient(mc -> mc.player.respawn());
		ctx.waitFor(mc -> !mc.player.isDeadOrDying() && mc.player.connection.hasClientLoaded());
		expectGoingOn(ctx, control, running, "after the player came back");
		cancelled.complete(null);
		ctx.waitTick();
		expect(CANCELLED, done.getNow(null), "cancelled after the player came back");
		GotoDriver.checkKeyboard(ctx, "after the player came back");
	}

	/** That the action still gets its ticks, and that no other one can start, whether the player is dead or alive. */
	private static void expectGoingOn(ClientGameTestContext ctx, PlayerControl control, Endless action, String when) {
		int before = action.ticks().get();
		ctx.waitTicks(2);
		if (action.ticks().get() == before) throw new AssertionError(when + ": the action should go on");
		ToolResult unavailable = ctx.computeOnClient(_ -> control.unavailable());
		expect(ToolResult.error(ErrorCode.BUSY, "already waiting"), unavailable, when);
	}

	private static void endsWhenThePlayerChangesDimension(ClientGameTestContext ctx, TestServerContext server, PlayerControl control) {
		var done = start(ctx, control, new Endless(), new CompletableFuture<>());
		GotoDriver.teleportAboveTheNether(ctx, server, 0, 0);
		expect(ToolResult.error(ErrorCode.NOT_BROKEN, "you respawned or changed dimension while waiting",
			"call get_status to see where you are now, then call again what you still need there"), done.getNow(null),
			"after changing dimension");
		GotoDriver.checkKeyboard(ctx, "after changing dimension");
	}

	private static CompletableFuture<ToolResult> start(ClientGameTestContext ctx, PlayerControl control, Action action,
			CompletableFuture<Void> cancelled) {
		return ctx.computeOnClient(mc -> control.start(mc.player, action, cancelled).done());
	}

	private static void expect(ToolResult expected, ToolResult actual, String when) {
		expect(expected, actual == null ? "no answer" : actual.text(), when);
	}

	private static void expect(ToolResult expected, String actual, String when) {
		if (!expected.text().equals(actual)) throw new AssertionError(when + ": expected <" + expected.text() + "> but was <" + actual + ">");
	}

	private static void expectTicks(int expected, Endless action, String when) {
		if (action.ticks().get() != expected) throw new AssertionError(when + ": expected " + expected + " ticks but it ran for " + action.ticks());
	}
}
