package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.core.BlockPos;

import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.target;

/** With others in the game, sleep waits in bed until enough of them sleep, and the night passes for all. */
public class SleepTogetherGameTest implements FabricClientGameTest {
	private static final BlockPos BED = new BlockPos(0, FEET, 2);
	private static final BlockPos THEIR_BED = BED.east(2);
	/** Longer than {@code sleep} stays in bed when the night does not pass although enough sleep. */
	private static final int LONG = 300;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			// Otherwise no night passes.
			server.runCommand("gamerule advance_time true");
			bed(ctx, server, BED);
			bed(ctx, server, THEIR_BED);
			Friend alex = Friend.joins(ctx, server, "Alex", THEIR_BED.north());
			waitsInBedForTheOthers(ctx, server, mcp, alex);
			sleepsAfterTheOthers(ctx, server, mcp, alex);
			getsUpWhenTheOthersStayAwake(ctx, server, mcp);
		}
	}

	private static void waitsInBedForTheOthers(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		night(ctx, server);
		var sleeping = lieDown(ctx, mcp);
		for (int i = 0; i < LONG; i++) {
			if (!server.computeOnServer(s -> player(s).isSleeping())) throw new AssertionError("the player should wait in bed, but got up after " + i + " ticks");
			ctx.waitTick();
		}
		alex.liesDown(server, THEIR_BED);
		String reply = mcp.await(ctx, "sleep", sleeping);
		// Who has come into the game comes with it.
		if (!reply.startsWith("OK slept=true spawn=set")) throw new AssertionError("the night should pass once Alex sleeps, but was <" + reply + ">");
		if (reply.contains("player_to_bed")) throw new AssertionError("whoever lies in bed need not decide about it, but was <" + reply + ">");
	}

	private static void sleepsAfterTheOthers(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		night(ctx, server);
		alex.liesDown(server, THEIR_BED);
		String reply = mcp.await(ctx, "sleep", mcp.send("sleep", target(BED)));
		if (!reply.startsWith("OK slept=true spawn=set")) throw new AssertionError("the night should pass once the player sleeps too, but was <" + reply + ">");
	}

	/** As long as the call may take. */
	private static void getsUpWhenTheOthersStayAwake(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		night(ctx, server);
		String reply = mcp.await(ctx, "sleep", lieDown(ctx, mcp));
		if (!reply.startsWith("ERR NOT_SLEPT | ") || !reply.contains(": 1 player slept, and it takes 2")) throw new AssertionError("the night does not pass, but was <" + reply + ">");
		// The server hears of it a moment later.
		ctx.waitTicks(10);
		if (server.computeOnServer(s -> player(s).isSleeping())) throw new AssertionError("the player should be up");
	}

	private static CompletableFuture<HttpResponse<String>> lieDown(ClientGameTestContext ctx, McpTestClient mcp) {
		var sleeping = mcp.send("sleep", target(BED));
		ctx.waitFor(mc -> mc.gui.screen() instanceof InBedChatScreen);
		return sleeping;
	}

	private static void bed(ClientGameTestContext ctx, TestServerContext server, BlockPos foot) {
		placeAsGenerated(ctx, server, foot, "red_bed[facing=south,part=foot]");
		placeAsGenerated(ctx, server, foot.south(), "red_bed[facing=south,part=head]");
	}

	private static void night(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("time set midnight");
		ctx.waitFor(mc -> mc.level.isDarkOutside());
	}
}
