package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import wayfarer.client.PauseControls;

/**
 * Pressing the pause key stops every tool but get_status, and get_status says so; pressing it again lets tools run again.
 */
public class PauseGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}

		try (TestSingleplayerContext _ = ctx.worldBuilder().create()) {
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround());
			expectStart("OK in_world=true", mcp.call(ctx, "get_status"), "before pausing");

			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			expectStart("OK paused=true in_world=true", mcp.call(ctx, "get_status"), "while paused");
			expectStart("ERR PAUSED | the player paused the AI", mcp.call(ctx, "get_surroundings"), "while paused");

			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			expectStart("OK in_world=true", mcp.call(ctx, "get_status"), "after resuming");
			expectStart("OK pos=", mcp.call(ctx, "get_surroundings"), "after resuming");
		}
	}

	private static void expectStart(String prefix, String actual, String when) {
		if (!actual.startsWith(prefix)) {
			throw new AssertionError(when + ": expected to start with <" + prefix + "> but was <" + actual + ">");
		}
	}
}
