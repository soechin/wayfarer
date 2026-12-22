package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import wayfarer.client.PauseControls;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.PathFinder;

import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.target;
import static wayfarer.gametest.GotoDriver.teleport;

/**
 * {@code goto} on a stone platform high in the air: it walks around a wall and up a one-block step to the target,
 * refuses targets it cannot use, and stops when the player pauses the AI, handing the keyboard back. The wall runs north
 * to south through the middle, with the start and the step on either side; the paused walk uses a row clear of it.
 */
public class GotoGameTest implements FabricClientGameTest {
	private static final int X = 12;
	private static final int Z = -5;
	/** High above any terrain, so only the blocks placed here matter. */
	private static final int Y = 250;
	private static final int FEET = Y + 1;
	private static final int PLATFORM_HALF_WIDTH = 6;
	private static final int WALL_HALF_LENGTH = 3;
	/** One block too high to climb, so the route has to go around. */
	private static final int WALL_HEIGHT = 2;
	private static final int SIDE = 3;
	private static final int FREE_ROW = Z + 5;
	private static final int ROW_START = X - 5;
	private static final int ROW_END = X + 5;
	/** The walk is under way, and far from its end, after this many blocks. */
	private static final int PAUSE_AFTER = 2;
	/** In the open air above the platform, where nobody can stand. */
	private static final int AIR_Y = Y + 10;
	/** Far beyond the largest vanilla render distance (32 chunks, 512 blocks), so never loaded. */
	private static final int UNLOADED_X = X + 10_000;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp = connect();

		check("ERR NOT_IN_WORLD | not in a world | hint=wait for the player to open a world",
			mcp.call(ctx, "goto", target(X, FEET, Z)), "on the title screen");

		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("difficulty peaceful");
			server.runCommand("time set noon");
			server.runCommand("fill " + (X - PLATFORM_HALF_WIDTH) + " " + Y + " " + (Z - PLATFORM_HALF_WIDTH) + " "
				+ (X + PLATFORM_HALF_WIDTH) + " " + Y + " " + (Z + PLATFORM_HALF_WIDTH) + " stone");
			server.runCommand("fill " + X + " " + FEET + " " + (Z - WALL_HALF_LENGTH) + " " + X + " " + (FEET + WALL_HEIGHT - 1)
				+ " " + (Z + WALL_HALF_LENGTH) + " stone");
			server.runCommand("setblock " + (X + SIDE) + " " + FEET + " " + Z + " stone");

			teleport(ctx, server, X - SIDE, FEET, Z);
			boolean seesUnloaded = ctx.computeOnClient(mc -> new LevelGrid(mc.level).cell(UNLOADED_X, FEET, Z) == Cell.UNLOADED
				&& new LevelGrid(mc.level).cell(X, FEET, Z) == Cell.SOLID);
			if (!seesUnloaded) throw new AssertionError("a far chunk should be unloaded and the wall solid");
			int stepTop = FEET + 1;
			check("OK pos=" + (X + SIDE) + "," + stepTop + "," + Z, mcp.call(ctx, "goto", target(X + SIDE, stepTop, Z)),
				"around the wall and up the step");
			boolean there = ctx.computeOnClient(mc -> mc.player.blockPosition().getX() == X + SIDE
				&& mc.player.blockPosition().getY() == stepTop && mc.player.blockPosition().getZ() == Z);
			if (!there) throw new AssertionError("the player is not on the step after goto said so");

			check("ERR NO_PATH | " + (X + SIDE) + "," + AIR_Y + "," + Z + " is not a place to stand | hint=at this x and z you can walk to y="
				+ stepTop, mcp.call(ctx, "goto", target(X + SIDE, AIR_Y, Z)), "for a target in the air above the step");
			String noRouteToWall = "ERR NO_PATH | no walking route to x=" + X + " z=" + Z + " at any height: you cannot walk out of the area you"
				+ " are in; the nearest place you can reach is " + (X + 1) + "," + FEET + "," + Z + " | hint=pick a target inside it";
			check(noRouteToWall, mcp.call(ctx, "goto", target(X, AIR_Y, Z)), "for a target in the air above the wall");
			// 64.4 blocks away, which must not read as 64.
			int far = X + SIDE + PathFinder.MAX_DISTANCE;
			int aside = Z + 7;
			check("ERR INVALID_ARGUMENT | " + far + "," + FEET + "," + aside + " is " + (PathFinder.MAX_DISTANCE + 1)
				+ " blocks away; goto goes at most " + PathFinder.MAX_DISTANCE + " | hint=go part of the way first",
				mcp.call(ctx, "goto", target(far, FEET, aside)), "for a target too far away");
			check("OK pos=" + (X - SIDE) + "," + FEET + "," + Z, mcp.call(ctx, "goto", target(X - SIDE, Z)), "back down, without a height");

			// A fence is higher than its block, and not a floor goto walks on. The player falls onto it, because right after a
			// teleport on the ground the client still has the block that held the player up before.
			server.runCommand("setblock " + ROW_START + " " + FEET + " " + Z + " oak_fence");
			server.runCommand("tp @a " + (ROW_START + 0.5) + " " + (FEET + 2) + " " + (Z + 0.5));
			ctx.waitFor(mc -> mc.player.onGround() && mc.player.getY() == FEET + 1.5);
			check("ERR NO_PATH | you are not standing on a floor goto can walk on, with room above it; under you is oak_fence"
				+ " | hint=ask the player, then try again", mcp.call(ctx, "goto", target(ROW_END, FEET, FREE_ROW)), "on a fence");

			teleport(ctx, server, ROW_START, FEET, FREE_ROW);
			var walk = mcp.send("goto", target(ROW_END, FEET, FREE_ROW));
			ctx.waitFor(mc -> mc.player.getX() >= ROW_START + PAUSE_AFTER);
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			String paused = mcp.await(ctx, "goto", walk);
			String prefix = "ERR PAUSED | the player paused the AI; stopped at ";
			checkStart(prefix, paused, "when paused");
			checkKeyboard(ctx, "after pausing");
			boolean shortOfTarget = ctx.computeOnClient(mc -> mc.player.blockPosition().getX() < ROW_END);
			if (!shortOfTarget) throw new AssertionError("after pausing, the player should be short of the target");

			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			check("OK pos=" + ROW_END + "," + FEET + "," + FREE_ROW, mcp.call(ctx, "goto", target(ROW_END, FEET, FREE_ROW)),
				"after resuming");

			teleport(ctx, server, ROW_START, FEET, FREE_ROW);
			var unwanted = mcp.send("goto", target(ROW_END, FEET, FREE_ROW));
			ctx.waitFor(mc -> mc.player.getX() >= ROW_START + PAUSE_AFTER);
			mcp.cancelLast();
			// Asking for something else right away works: the walk that was cancelled is over.
			check("OK pos=" + ROW_START + "," + FEET + "," + FREE_ROW, mcp.call(ctx, "goto", target(ROW_START, FEET, FREE_ROW)),
				"back after cancelling");
			checkStart("ERR STUCK | the call was cancelled; stopped at ", mcp.await(ctx, "goto", unwanted), "when cancelled");
			checkKeyboard(ctx, "after cancelling");

			var abandoned = mcp.send("goto", target(ROW_END, FEET, FREE_ROW));
			ctx.waitFor(mc -> mc.player.getX() >= ROW_START + PAUSE_AFTER);
			McpTestClient again = connect();
			check("OK pos=" + ROW_START + "," + FEET + "," + FREE_ROW, again.call(ctx, "goto", target(ROW_START, FEET, FREE_ROW)),
				"back after connecting again");
			checkStart("ERR STUCK | the call was cancelled; stopped at ", mcp.await(ctx, "goto", abandoned), "of the old connection");
			mcp = again;
			teleport(ctx, server, ROW_END, FEET, FREE_ROW);

			int wallTop = FEET + WALL_HEIGHT;
			String noRoute = "ERR NO_PATH | no walking route to " + X + "," + wallTop + "," + Z;
			String nearest = "; the nearest place you can reach is " + (X + 1) + "," + FEET + "," + Z;
			check(noRoute + ": you cannot walk out of the area you are in" + nearest + " | hint=pick a target inside it",
				mcp.call(ctx, "goto", target(X, wallTop, Z)), "for the top of the wall, with no way off the platform");
			check(noRouteToWall, mcp.call(ctx, "goto", target(X, Z)), "for the wall, without a height");

			// At the smallest render distance, 2 chunks, a target as far away as goto allows is not loaded.
			int edge = ROW_END + PathFinder.MAX_DISTANCE;
			server.runCommand("fill " + ROW_END + " " + Y + " " + FREE_ROW + " " + edge + " " + Y + " " + FREE_ROW + " stone");
			ctx.runOnClient(mc -> mc.options.renderDistance().set(2));
			ctx.waitFor(mc -> new LevelGrid(mc.level).cell(edge, FEET, FREE_ROW) == Cell.UNLOADED);
			check("ERR NO_PATH | " + edge + "," + FEET + "," + FREE_ROW + " is not loaded yet, so its blocks are unknown"
				+ " | hint=go part of the way first", mcp.call(ctx, "goto", target(edge, FEET, FREE_ROW)), "for a target that is not loaded");
			check(noRoute + " in the loaded area" + nearest + " | hint=pick another target, or call surroundings to look around",
				mcp.call(ctx, "goto", target(X, wallTop, Z)), "for the top of the wall, with a way into the area that is not loaded");
		}
	}

	private static McpTestClient connect() {
		try {
			return McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
	}
}
