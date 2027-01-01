package wayfarer.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import wayfarer.client.PauseControls;

/**
 * Pressing the pause key stops every tool but get_status, which waits until it is pressed again and says so; then tools run again. Holding it
 * counts as one press. In a loading screen, which comes after respawning, it pauses as well, also when it is pressed just before the
 * screen opens.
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
			expectStart("OK paused=true in_world=true", mcp.statusInPause(ctx), "while paused");
			expectStart("ERR PAUSED | the user paused you", mcp.call(ctx, "get_surroundings"), "while paused");

			var status = mcp.send("get_status", new JsonObject());
			ctx.waitTicks(20);
			if (status.isDone()) throw new AssertionError("get_status should wait for the end of the pause, but answered " + mcp.await(ctx, "get_status", status));
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			expectStart("OK in_world=true", mcp.await(ctx, "get_status", status), "once the player lets it go on");
			expectStart("OK in_world=true", mcp.call(ctx, "get_status"), "after resuming");
			expectStart("OK pos=", mcp.call(ctx, "get_surroundings"), "after resuming");

			ctx.getInput().holdKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			repeatKey(ctx);
			ctx.getInput().releaseKey(PauseControls.DEFAULT_KEY);
			expectStart("OK paused=true", mcp.statusInPause(ctx), "after holding the key");
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			expectStart("OK in_world=true", mcp.call(ctx, "get_status"), "after pressing it again");

			// Nothing is loading, so it stays open until the test closes it.
			ctx.runOnClient(mc -> mc.gui.setScreen(new LevelLoadingScreen(new LevelLoadTracker(), LevelLoadingScreen.Reason.OTHER)));
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
			expectStart("OK paused=true", mcp.statusInPause(ctx), "after pressing it in a loading screen");
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			expectStart("OK in_world=true", mcp.call(ctx, "get_status"), "after the loading screen");

			ctx.getInput().holdKey(PauseControls.DEFAULT_KEY);
			ctx.runOnClient(mc -> mc.gui.setScreen(new LevelLoadingScreen(new LevelLoadTracker(), LevelLoadingScreen.Reason.OTHER)));
			ctx.waitTick();
			ctx.getInput().releaseKey(PauseControls.DEFAULT_KEY);
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
			expectStart("OK paused=true", mcp.statusInPause(ctx), "after pressing it in the tick in which a screen opens");
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			expectStart("OK in_world=true", mcp.call(ctx, "get_status"), "after the second screen");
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
