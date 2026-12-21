package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The AI side can reach the running game over MCP, and {@code status} reports what the client sees:
 * nothing on the title screen, and the dimension, position, health, food and mode once in a world.
 */
public class StatusGameTest implements FabricClientGameTest {
	/** Design choice: any column away from spawn works; the test reads the ground height there. */
	private static final int X = 12;
	private static final int Z = -5;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}

		check("OK in_world=false", mcp.call(ctx, "status"), "on the title screen");

		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			int ground = world.getServer().computeOnServer(s -> s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING, X, Z));
			world.getServer().runCommand("tp @a " + X + " " + ground + " " + Z);
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround() && mc.player.blockPosition().getX() == X
				&& mc.player.blockPosition().getZ() == Z);
			String actual = mcp.call(ctx, "status");
			String expected = ctx.computeOnClient(mc -> {
				BlockPos pos = mc.player.blockPosition();
				return "OK in_world=true dim=minecraft:overworld pos=" + X + "," + pos.getY() + "," + Z
					+ " health=" + Math.round(mc.player.getMaxHealth()) + " food=" + FoodConstants.MAX_FOOD
					+ " mode=" + mc.gameMode.getPlayerMode().getName();
			});
			check(expected, actual, "in a new world after teleporting");
		}
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("status " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
