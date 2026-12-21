package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.KeyboardInput;
import wayfarer.client.PauseControls;
import wayfarer.core.nav.PathFinder;

/**
 * {@code goto} on a stone platform high in the air: it walks around a wall and up a one-block step to the target,
 * refuses targets it cannot use, and stops when the player pauses the AI, handing the keyboard back.
 */
public class GotoGameTest implements FabricClientGameTest {
	/** Design choice: any column away from spawn works. */
	private static final int X = 12;
	private static final int Z = -5;
	/** Design choice: high above any terrain, so only the blocks placed here matter. */
	private static final int Y = 250;
	private static final int FEET = Y + 1;
	/** Design choice: room to walk around the wall's ends. */
	private static final int PLATFORM_HALF_WIDTH = 6;
	/** Design choice: the wall at x = X reaches this far north and south of Z, leaving a free row at Z + 5. */
	private static final int WALL_HALF_LENGTH = 3;
	/** Design choice: one block too high to climb, so the route has to go around. */
	private static final int WALL_HEIGHT = 2;
	/** Design choice: start and step on either side of the wall. */
	private static final int SIDE = 3;
	/** Design choice: the row for the paused walk, clear of the wall. */
	private static final int FREE_ROW = Z + 5;
	private static final int ROW_START = X - 5;
	private static final int ROW_END = X + 5;
	/** Design choice: the walk is under way, and far from its end, after this many blocks. */
	private static final int PAUSE_AFTER = 2;
	/** Design choice: a target in the open air above the platform, where nobody can stand. */
	private static final int AIR_Y = Y + 10;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}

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

			teleport(ctx, server, X - SIDE, Z);
			int stepTop = FEET + 1;
			check("OK pos=" + (X + SIDE) + "," + stepTop + "," + Z, mcp.call(ctx, "goto", target(X + SIDE, stepTop, Z)),
				"around the wall and up the step");
			boolean there = ctx.computeOnClient(mc -> mc.player.blockPosition().getX() == X + SIDE
				&& mc.player.blockPosition().getY() == stepTop && mc.player.blockPosition().getZ() == Z);
			if (!there) throw new AssertionError("the player is not on the step after goto said so");

			check("ERR NO_PATH | " + X + "," + AIR_Y + "," + Z + " is not a place to stand: it needs a full block below and two free blocks"
				+ " | hint=pick another target, or call surroundings to look around",
				mcp.call(ctx, "goto", target(X, AIR_Y, Z)), "for a target in the air");
			int far = X + SIDE + PathFinder.MAX_DISTANCE + 1;
			check("ERR INVALID_ARGUMENT | " + far + "," + FEET + "," + Z + " is " + (PathFinder.MAX_DISTANCE + 1)
				+ " blocks away; goto goes at most " + PathFinder.MAX_DISTANCE + " | hint=go part of the way first",
				mcp.call(ctx, "goto", target(far, FEET, Z)), "for a target too far away");

			teleport(ctx, server, ROW_START, FREE_ROW);
			var walk = mcp.send("goto", target(ROW_END, FEET, FREE_ROW));
			ctx.waitFor(mc -> mc.player.getX() >= ROW_START + PAUSE_AFTER);
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			String paused = mcp.await(ctx, "goto", walk);
			String prefix = "ERR PAUSED | the player paused the AI; stopped at ";
			if (!paused.startsWith(prefix)) throw new AssertionError("goto when paused: expected <" + prefix + "...> but was <" + paused + ">");
			boolean handedBack = ctx.computeOnClient(mc -> mc.player.input instanceof KeyboardInput
				&& mc.player.blockPosition().getX() < ROW_END);
			if (!handedBack) throw new AssertionError("after pausing, the player should be short of the target with keyboard input");

			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			check("OK pos=" + ROW_END + "," + FEET + "," + FREE_ROW, mcp.call(ctx, "goto", target(ROW_END, FEET, FREE_ROW)),
				"after resuming");
		}
	}

	private static void teleport(ClientGameTestContext ctx, TestServerContext server, int x, int z) {
		server.runCommand("tp @a " + (x + 0.5) + " " + FEET + " " + (z + 0.5));
		ctx.waitFor(mc -> mc.player != null && mc.player.onGround() && mc.player.blockPosition().getX() == x
			&& mc.player.blockPosition().getY() == FEET && mc.player.blockPosition().getZ() == z);
	}

	private static JsonObject target(int x, int y, int z) {
		JsonObject o = new JsonObject();
		o.addProperty("x", x);
		o.addProperty("y", y);
		o.addProperty("z", z);
		return o;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("goto " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
