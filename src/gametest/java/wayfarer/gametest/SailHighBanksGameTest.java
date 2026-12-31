package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import wayfarer.client.PauseControls;
import wayfarer.core.sailing.SailReport;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.GotoDriver.target;
import static wayfarer.gametest.GotoDriver.teleport;
import static wayfarer.gametest.SailScene.check;
import static wayfarer.gametest.SailScene.draw;
import static wayfarer.gametest.SailScene.sails;
import static wayfarer.gametest.SailScene.sit;

/**
 * {@code sail} over a river whose banks are all one block higher than the water. Nobody gets onto one from the water, so the player gets out onto the top of the boat
 * and jumps, and nobody picks a boat up from there, so it stays on the water.
 */
public class SailHighBanksGameTest implements FabricClientGameTest {
	/** The first row of blocks on the southern bank. */
	private static final int SOUTH = 15;
	/** The last one on the northern bank. */
	private static final int NORTH = 2;
	/**
	 * Within so many ticks after they have got out they are on the bank. Measured: 10 when the first jump gets them there. Derived: one that misses it takes 12 until they
	 * are back on the boat, so a second one gets them there after 20 at the soonest.
	 */
	private static final int ONE_JUMP = 15;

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
			server.runCommand("gamemode survival @a");
			server.runCommand("difficulty peaceful");
			crossesThereAndBack(ctx, server, mcp);
			getsOutWhileTheBoatBobs(ctx, server, mcp);
			goesOnFromTheTopOfTheBoat(ctx, server, mcp);
			goesOnAfterAFall(ctx, server, mcp);
			takesTheBoatAlongFromALoweredBank(ctx, server, mcp);
		}
	}

	/** 12 blocks wide. The walls at its ends stand alone, so that nobody walks around it. */
	private static void drawRiver(ClientGameTestContext ctx, TestServerContext server) {
		String bank = " " + "H".repeat(13) + " ";
		draw(ctx, server, Stream.of(IntStream.rangeClosed(0, NORTH).mapToObj(_ -> bank), IntStream.range(NORTH + 1, SOUTH).mapToObj(_ -> "W" + "~".repeat(13) + "W"),
			IntStream.range(0, 6).mapToObj(_ -> bank)).flatMap(rows -> rows).toList());
	}

	/** With the same boat, which waits for them on the water. */
	private static void crossesThereAndBack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String kind : List.of("oak_boat", "oak_chest_boat", "bamboo_raft")) {
			drawRiver(ctx, server);
			teleport(ctx, server, 7, FEET + 1, 0);
			carry(ctx, server, 0, List.of(kind));
			lands(ctx, mcp, target(7, 19), SOUTH, kind, "there with " + kind);
			expectCarried(ctx, server, "", "there with " + kind);
			lands(ctx, mcp, target(7, 0), NORTH, kind, "back with " + kind);
		}
	}

	/**
	 * So near to the bank that it still bobs up and down when they get there, each time in another part of that. Their first jump takes them onto the bank: whoever falls
	 * back onto the boat is put back by the server again and again, and only luck gets them there in time.
	 */
	private static void getsOutWhileTheBoatBobs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int i = 0; i < 6; i++) {
			drawRiver(ctx, server);
			carry(ctx, server, 0, List.of("stick"));
			sit(ctx, server, "oak_boat", 7, 11 + i / 2.0, "");
			String when = "from z=" + (11 + i / 2.0);
			var sailing = mcp.send("sail", target(7, 19));
			waitUntilOut(ctx);
			ctx.waitTicks(ONE_JUMP);
			double height = ctx.computeOnClient(mc -> mc.player.getY());
			if (height != FEET + 1) throw new AssertionError(when + ": the first jump should take the player onto the bank, but their feet are at y=" + height);
			checkLanded(ctx, target(7, 19), SOUTH, "oak_boat", mcp.await(ctx, "sail", sailing), when);
		}
	}

	private static void goesOnFromTheTopOfTheBoat(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		drawRiver(ctx, server);
		teleport(ctx, server, 7, FEET + 1, 1);
		carry(ctx, server, 0, List.of("oak_boat"));
		var sailing = mcp.send("sail", target(7, 19));
		waitUntilOut(ctx);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "sail", sailing);
		GotoDriver.checkKeyboard(ctx, "after a pause on top of the boat");
		if (!reply.matches("ERR PAUSED \\| the user paused you while sailing to x=7 z=19; you are at [67]," + FEET + ",1[34], and your oak_boat at [67]," + Y
			+ ",1[34] stays on the water until you call sail again \\| hint=call get_status until .*")) throw new AssertionError("a pause on top of the boat: " + reply);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTicks(20);
		lands(ctx, mcp, target(7, 19), SOUTH, "oak_boat", "from the top of the boat");
	}

	/** Something takes them off the boat before they get onto the bank. */
	private static void goesOnAfterAFall(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		drawRiver(ctx, server);
		teleport(ctx, server, 7, FEET + 1, 1);
		carry(ctx, server, 0, List.of("oak_boat"));
		var sailing = mcp.send("sail", target(7, 19));
		waitUntilOut(ctx);
		server.runCommand("tp @p 2.5 " + Y + " 13.5");
		String reply = mcp.await(ctx, "sail", sailing);
		if (!reply.matches("ERR STUCK \\| stuck at \\d+,\\d+,14 on the way to [678]," + (FEET + 1) + ",15, and your oak_boat at [67]," + Y
			+ ",1[34] stays on the water until you call sail again \\| hint=call it again with the same target; when that fails too, pick another target")) {
			throw new AssertionError("after a fall: " + reply);
		}
		ctx.waitTicks(20);
		lands(ctx, mcp, target(7, 19), SOUTH, "oak_boat", "after a fall");
	}

	/** The next call is for the boat alone then, because they are on the right side already. */
	private static void takesTheBoatAlongFromALoweredBank(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		drawRiver(ctx, server);
		teleport(ctx, server, 7, FEET + 1, 1);
		carry(ctx, server, 0, List.of("stone_pickaxe", "oak_boat"));
		lands(ctx, mcp, target(7, 19), SOUTH, "oak_boat", "before the bank is lowered");
		check("ERR NO_PATH | no way over the water was found that takes you nearer to x=7 z=19 than you are and is quicker than to walk | hint=call goto with the same target, and make_path when goto finds no way",
			mcp.call(ctx, "sail", target(7, 19)), "on the other side");
		BlockPos beside = new BlockPos(boatAt(ctx).getX(), FEET, SOUTH);
		// What it drops can fall into the water, out of reach of break_block, and come along with the boat then.
		server.runCommand("gamerule block_drops false");
		String broken = mcp.call(ctx, "break_block", BlockScene.target(beside));
		server.runCommand("gamerule block_drops true");
		if (!broken.startsWith("OK broke=stone")) throw new AssertionError("the bank beside the boat should break: " + broken);
		sails(ctx, mcp, target(7, 19), SOUTH, "oak_boat", "from the lowered bank");
	}

	private static void waitUntilOut(ClientGameTestContext ctx) {
		ctx.waitFor(mc -> mc.player.isPassenger());
		ctx.waitFor(mc -> !mc.player.isPassenger());
	}

	private static BlockPos boatAt(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> SailScene.boats(mc.level.entitiesForRendering()).getFirst().blockPosition());
	}

	/** Calls {@code sail}, which takes the player onto the high bank in the row of blocks at z at once, and leaves the boat on the water. */
	private static void lands(ClientGameTestContext ctx, McpTestClient mcp, JsonObject target, int z, String kind, String when) {
		checkLanded(ctx, target, z, kind, mcp.call(ctx, "sail", target), when);
	}

	private static void checkLanded(ClientGameTestContext ctx, JsonObject target, int z, String kind, String reply, String when) {
		BlockPos at = ctx.computeOnClient(mc -> mc.player.blockPosition());
		if (at.getY() != FEET + 1 || at.getZ() != z || !ctx.computeOnClient(mc -> mc.player.onGround())) {
			throw new AssertionError(when + ": the player should be on the bank at z=" + z + " but is at " + at + ": " + reply);
		}
		if (ctx.computeOnClient(mc -> SailScene.boats(mc.level.entitiesForRendering()).size()) != 1) throw new AssertionError(when + ": the boat should be on the water: " + reply);
		int left = Math.abs(target.get("x").getAsInt() - at.getX()) + Math.abs(target.get("z").getAsInt() - z);
		check("OK pos=" + BlockScene.text(at) + " left=" + left + " left_boat=\"" + kind + " at " + BlockScene.text(boatAt(ctx)) + "\" why=\"" + SailReport.TOO_HIGH
			+ "\" hint=\"call goto with the same target to go the rest of the way on foot; when water is in the way again, call sail again\"", reply, when);
	}
}
