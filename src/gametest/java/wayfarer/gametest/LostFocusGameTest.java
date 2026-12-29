package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import wayfarer.client.PauseControls;
import wayfarer.gametest.mixin.OtherWindow;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/**
 * With another window in front, vanilla's pause menu opens only while the AI does not play, and goes away when it begins. While the AI listens to the server,
 * the menu does not open however long it thinks. One that the player has opened stays.
 */
public class LostFocusGameTest implements FabricClientGameTest {
	/** The AI of the test before may count as playing for 30 seconds yet; vanilla waits half a second more, however fast the ticks are. */
	private static final int UNTIL_IT_OPENS = 40 * 20;
	/** Vanilla's half a second has passed once the menu has opened, and from then on it asks for one in every frame. */
	private static final int A_WHILE = 20;
	/** The server sees that an AI has gone within some 4 seconds of real time, however fast the ticks are, and vanilla waits half a second more. */
	private static final long UNTIL_IT_IS_GONE = TimeUnit.SECONDS.toNanos(20);

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		boolean before = ctx.computeOnClient(mc -> mc.options.pauseOnLostFocus);
		try (TestSingleplayerContext _ = ctx.worldBuilder().create()) {
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround());
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = true);

			look(ctx, false);
			ctx.waitFor(LostFocusGameTest::menuIsOpen, UNTIL_IT_OPENS);
			mcp.call(ctx, "get_status");
			ctx.waitFor(mc -> mc.gui.screen() == null && !mc.isPaused());
			ctx.waitTicks(A_WHILE);
			if (ctx.computeOnClient(mc -> mc.gui.screen() != null)) throw new AssertionError("the menu should not open while the AI plays");

			ctx.setScreen(() -> new PauseScreen(true));
			mcp.call(ctx, "get_status");
			ctx.waitTicks(A_WHILE);
			if (!ctx.computeOnClient(LostFocusGameTest::menuIsOpen)) throw new AssertionError("the menu that the player opened should stay");
			ctx.setScreen(() -> null);

			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitFor(LostFocusGameTest::menuIsOpen);
			mcp.call(ctx, "get_status");
			ctx.waitTicks(A_WHILE);
			if (!ctx.computeOnClient(LostFocusGameTest::menuIsOpen)) throw new AssertionError("the menu should stay while the AI is paused");
			look(ctx, true);
			ctx.setScreen(() -> null);
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();

			thinksForLong(ctx, mcp);
		} finally {
			look(ctx, true);
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = before);
		}
	}

	/** For longer than an AI counts as playing that does not listen. */
	private static void thinksForLong(ClientGameTestContext ctx, McpTestClient mcp) {
		try (InputStream _ = mcp.listen()) {
			look(ctx, false);
			for (int i = 0; i < UNTIL_IT_OPENS; i++) {
				ctx.waitTick();
				if (ctx.computeOnClient(mc -> mc.gui.screen() != null)) throw new AssertionError("the menu should not open while the AI thinks, but did after " + i + " ticks");
			}
		} catch (IOException e) {
			throw new AssertionError("cannot stop to listen", e);
		}
		long end = System.nanoTime() + UNTIL_IT_IS_GONE;
		while (!ctx.computeOnClient(LostFocusGameTest::menuIsOpen)) {
			if (System.nanoTime() > end) throw new AssertionError("the menu should open again once the AI has gone");
			ctx.waitTick();
		}
		look(ctx, true);
		ctx.setScreen(() -> null);
	}

	/** @param atTheGame whether the game is in front, or another window */
	private static void look(ClientGameTestContext ctx, boolean atTheGame) {
		ctx.runOnClient(mc -> ((OtherWindow) (Object) mc.getWindow()).wayfarer$setFocused(atTheGame));
	}

	private static boolean menuIsOpen(Minecraft mc) {
		return mc.gui.screen() instanceof PauseScreen && mc.isPaused();
	}
}
