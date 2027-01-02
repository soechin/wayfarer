package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.ChatVisiblity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.GotoDriver.target;

/** The AI says something in the chat and hears what another player says there, whatever it is doing. */
public class SayGameTest implements FabricClientGameTest {
	private static final BlockPos FRIEND = new BlockPos(-5, FEET, 0);

	/** What the server has shown in the chat, each with the name of who said it. */
	private final List<String> shown = new CopyOnWriteArrayList<>();
	private final AtomicBoolean hides = new AtomicBoolean();

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((_, _, _) -> !hides.get());
		ServerMessageEvents.CHAT_MESSAGE.register((message, sender, _) -> shown.add(sender.getGameProfile().name() + ": " + message.signedContent()));
		check("ERR NOT_IN_WORLD | not in a world | hint=ask the user to open a world, then call get_status", say(ctx, mcp, "hello"), "on the title screen");
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server, -10, 0);
			Friend alex = Friend.joins(ctx, server, "Alex", FRIEND);
			// That Alex has joined.
			mcp.call(ctx, "get_status");
			saysSomething(ctx, mcp);
			hearsSomething(ctx, server, mcp, alex);
			talksWhileWalking(ctx, server, mcp, alex);
			leavesWhatTheUserTypes(ctx, mcp);
			refusesWhatTheServerWouldNotTake(ctx, mcp);
			saysThatTheChatIsOff(ctx, mcp);
			saysThatTheServerHidesIt(ctx, mcp);
		}
	}

	/** Several messages with a second between two of them, so that no server takes them for spam. What the player says is no news for the AI. */
	private void saysSomething(ClientGameTestContext ctx, McpTestClient mcp) {
		String me = ctx.computeOnClient(mc -> mc.player.getGameProfile().name());
		long start = System.nanoTime();
		check("OK said=\"[AI] I am at 12 64 -5\"", say(ctx, mcp, "I am at\n12 64 -5"), "the first message");
		check("OK said=\"[AI] 我在挖礦，'等一下' 回去\"", say(ctx, mcp, "我在挖礦，\"等一下\" 回去"), "one in Chinese with quotes");
		check("OK said=\"[AI] " + "x".repeat(251) + "\"", say(ctx, mcp, "x".repeat(251)), "the longest");
		long ms = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
		if (ms < 2_000) throw new AssertionError("three messages within " + ms + " ms");
		expectShown(List.of(me + ": [AI] I am at 12 64 -5", me + ": [AI] 我在挖礦，\"等一下\" 回去", me + ": [AI] " + "x".repeat(251)));
		ctx.runOnClient(mc -> mc.player.connection.sendChat("typed by the user"));
		ctx.waitFor(_ -> shown.contains(me + ": typed by the user"));
		ctx.waitTicks(5);
		expectEvents(ctx, mcp, "");
		shown.clear();
	}

	private static void hearsSomething(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		alex.says(server, "where is\n\"home\"?");
		alex.whispers(server, server.computeOnServer(s -> player(s.getPlayerList().getPlayers(), alex)), "only for you");
		ctx.waitTicks(5);
		expectEvents(ctx, mcp, "\nevents\n- player_said name=Alex text=\"where is 'home'?\"\n- player_said name=Alex private=true text=\"only for you\"");
		expectEvents(ctx, mcp, "");
	}

	private static ServerPlayer player(List<ServerPlayer> all, Friend alex) {
		return all.stream().filter(one -> one != alex.player()).findFirst().orElseThrow();
	}

	/** The walk goes on, and the answer of whichever call comes first has what Alex says. */
	private void talksWhileWalking(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		// So that the message need not wait, because the walk could be over by then.
		LockSupport.parkUntil(System.currentTimeMillis() + 1_000);
		var walk = mcp.send("goto", target(10, FEET, 0));
		ctx.waitFor(mc -> mc.player.getX() > 1);
		alex.says(server, "wait for me");
		ctx.waitTicks(3);
		check("OK said=\"[AI] on my way\"\nevents\n- player_said name=Alex text=\"wait for me\"", say(ctx, mcp, "on my way"), "on the way");
		if (walk.isDone()) throw new AssertionError("the player should still be walking");
		String reply = mcp.await(ctx, "goto", walk);
		if (!reply.startsWith("OK ") || reply.contains("player_said")) throw new AssertionError("the walk should arrive and not tell it again: " + reply);
		shown.clear();
	}

	private static void leavesWhatTheUserTypes(ClientGameTestContext ctx, McpTestClient mcp) {
		ctx.setScreen(() -> new ChatScreen("half a sen", false));
		check("OK said=\"[AI] hi\"", say(ctx, mcp, "hi"), "while the user types");
		ctx.runOnClient(mc -> {
			if (!(mc.gui.screen() instanceof ChatScreen)) throw new AssertionError("the chat of the user should stay open");
		});
		ctx.setScreen(() -> null);
	}

	private void refusesWhatTheServerWouldNotTake(ClientGameTestContext ctx, McpTestClient mcp) {
		shown.clear();
		check("ERR INVALID_ARGUMENT | the text begins with / as a command does, and say only talks | hint=begin it with another character", say(ctx, mcp, "/kill"), "a command");
		check("ERR INVALID_ARGUMENT | the text has 252 characters, and a message has room for 251 | hint=shorten it, or say the rest with another call",
			say(ctx, mcp, "x".repeat(252)), "too long");
		check("ERR INVALID_ARGUMENT | the text has a character that the game does not allow in one | hint=leave out \u00a7 and control characters",
			say(ctx, mcp, "\u00a7cred"), "a color");
		check("ERR INVALID_ARGUMENT | missing text", mcp.call(ctx, "say"), "without a text");
		ctx.waitTicks(5);
		expectShown(List.of());
	}

	private static void saysThatTheChatIsOff(ClientGameTestContext ctx, McpTestClient mcp) {
		ctx.runOnClient(mc -> mc.options.chatVisibility().set(ChatVisiblity.SYSTEM));
		check("ERR NOT_ALLOWED | the chat is turned off in the options of the game or for the account of the user | hint=tell the user that, and go on without it",
			say(ctx, mcp, "hello"), "with the chat turned off");
		ctx.runOnClient(mc -> mc.options.chatVisibility().set(ChatVisiblity.FULL));
	}

	private void saysThatTheServerHidesIt(ClientGameTestContext ctx, McpTestClient mcp) {
		hides.set(true);
		McpTestClient.giveUpAfter(1_000L);
		check("ERR NOT_SAID | the server has not shown the message in the chat for 5 seconds | hint=tell the user that the other players may not have read it, and go on",
			say(ctx, mcp, "hidden"), "on a server that hides it");
		hides.set(false);
		McpTestClient.giveUpAfter(null);
		check("OK said=\"[AI] here again\"", say(ctx, mcp, "here again"), "after that");
	}

	private static String say(ClientGameTestContext ctx, McpTestClient mcp, String text) {
		JsonObject args = new JsonObject();
		args.addProperty("text", text);
		return mcp.call(ctx, "say", args);
	}

	private void expectShown(List<String> expected) {
		if (!shown.equals(expected)) throw new AssertionError("the chat should have " + expected + " but has " + shown);
	}

	/** That the next reply ends with just these events. */
	private static void expectEvents(ClientGameTestContext ctx, McpTestClient mcp, String events) {
		String reply = mcp.call(ctx, "get_status");
		int start = reply.indexOf("\nevents");
		String actual = start < 0 ? "" : reply.substring(start);
		if (!actual.equals(events)) throw new AssertionError("expected the events <" + events + "> but was <" + actual + ">");
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError(when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
