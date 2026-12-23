package wayfarer.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.input.KeyEvent;
import wayfarer.client.PauseControls;

/**
 * Pressing the pause key stops every tool but get_status, and get_status says so; pressing it again lets tools run again. Holding it
 * counts as one press.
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

			ctx.getInput().holdKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			repeatKey(ctx);
			ctx.getInput().releaseKey(PauseControls.DEFAULT_KEY);
			expectStart("OK paused=true", mcp.call(ctx, "get_status"), "after holding the key");
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			expectStart("OK in_world=true", mcp.call(ctx, "get_status"), "after pressing it again");
		}
	}

	/** What the system sends while the pause key is held: another press, in one tick after the other. */
	static void repeatKey(ClientGameTestContext ctx) {
		// An odd number, which would pause or resume if they counted.
		for (int i = 0; i < 3; i++) {
			ctx.runOnClient(mc -> mc.keyboardHandler.keyPress(mc.getWindow().handle(), InputConstants.REPEAT,
				new KeyEvent(PauseControls.DEFAULT_KEY, 0, 0, true)));
			ctx.waitTick();
		}
	}

	private static void expectStart(String prefix, String actual, String when) {
		if (!actual.startsWith(prefix)) {
			throw new AssertionError(when + ": expected to start with <" + prefix + "> but was <" + actual + ">");
		}
	}
}
