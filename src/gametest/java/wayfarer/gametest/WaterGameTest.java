package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import wayfarer.client.PauseControls;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;

/** The player in a deep river, on a block of stone high in the air: they stay at the surface while the AI thinks. */
public class WaterGameTest implements FabricClientGameTest {
	private static final int HALF = 12;
	private static final int DEPTH = 9;
	/** Deep enough for a player who sinks to have the head under water. */
	private static final int BOTTOM = Y - 7;
	private static final int RIVER_HALF_WIDTH = 5;
	/** Whoever sinks has the head under water after a second. */
	private static final int THINKS = 100;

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
			BlockScene.build(ctx, server);
			river(ctx, server);
			staysAtTheSurface(ctx, server, mcp);
			leavesTheKeyboardToThePlayer(ctx, server, mcp);
		}
	}

	private static void staysAtTheSurface(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		into(ctx, server, 0, Y, 0);
		mcp.call(ctx, "get_status");
		ctx.waitTicks(THINKS);
		checkAfloat(ctx, "while the AI thinks");
		carry(ctx, server, 0, List.of("golden_apple"));
		JsonObject apple = new JsonObject();
		apple.addProperty("item", "golden_apple");
		checkStart("OK ate=golden_apple", mcp.call(ctx, "eat", apple), "while swimming");
		checkAfloat(ctx, "after eating");
	}

	/** Whoever sits there can dive, and nothing swims for them while the AI is paused. */
	private static void leavesTheKeyboardToThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		into(ctx, server, 0, Y, 0);
		mcp.call(ctx, "get_status");
		ctx.getInput().holdKey(options -> options.keyShift);
		ctx.waitFor(mc -> mc.player.getY() < Y - 1);
		ctx.getInput().releaseKey(options -> options.keyShift);
		ctx.waitFor(mc -> mc.player.getY() > Y);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitFor(mc -> mc.player.getY() < Y - 1);
		checkKeyboard(ctx, "in water while paused");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitFor(mc -> mc.player.getY() > Y);
	}

	private static void solid(TestServerContext server) {
		server.runCommand("fill -" + HALF + " " + FEET + " -" + HALF + " " + HALF + " " + (FEET + 1) + " " + HALF + " air");
		server.runCommand("fill -" + HALF + " " + (Y - DEPTH) + " -" + HALF + " " + HALF + " " + Y + " " + HALF + " stone");
	}

	/** Still water between walls at the ends that hold it, and nothing on the banks. Nobody gets over the walls, or around them. */
	private static void river(ClientGameTestContext ctx, TestServerContext server) {
		solid(server);
		server.runCommand("fill -" + RIVER_HALF_WIDTH + " " + BOTTOM + " -" + (HALF - 1) + " " + RIVER_HALF_WIDTH + " " + Y + " " + (HALF - 1) + " water");
		for (int end : new int[] {-HALF, HALF}) {
			server.runCommand("fill -" + RIVER_HALF_WIDTH + " " + FEET + " " + end + " " + RIVER_HALF_WIDTH + " " + (FEET + 1) + " " + end + " stone");
		}
		ctx.waitFor(mc -> mc.level.isWaterAt(new BlockPos(0, Y, 0)) && mc.level.isEmptyBlock(new BlockPos(RIVER_HALF_WIDTH + 1, FEET, 0)));
	}

	/** Puts the player into the water with the feet in the middle of that block. */
	private static void into(ClientGameTestContext ctx, TestServerContext server, int x, int y, int z) {
		server.runCommand("tp @a " + (x + 0.5) + " " + (y + 0.1) + " " + (z + 0.5));
		BlockPos feet = new BlockPos(x, y, z);
		ctx.waitFor(mc -> mc.player.isInWater() && mc.player.blockPosition().equals(feet));
	}

	private static void checkAfloat(ClientGameTestContext ctx, String when) {
		boolean breathes = ctx.computeOnClient(mc -> mc.player.getAirSupply() == mc.player.getMaxAirSupply() && mc.player.getY() > Y);
		if (!breathes) throw new AssertionError(when + ": the player should be at the surface, but is at " + ctx.computeOnClient(mc -> mc.player.position()));
	}
}
