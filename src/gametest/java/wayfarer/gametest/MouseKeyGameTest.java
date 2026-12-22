package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import wayfarer.client.MouseKey;

/** The mouse key lets go of the mouse while the game goes on, and takes it back. */
public class MouseKeyGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext ctx) {
		try (TestSingleplayerContext _ = ctx.worldBuilder().create()) {
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround());
			ctx.runOnClient(mc -> mc.mouseHandler.grabMouse());
			expectGrabbed(ctx, true, "before pressing the key");

			ctx.getInput().pressKey(MouseKey.DEFAULT_KEY);
			ctx.waitTick();
			expectGrabbed(ctx, false, "after pressing the key");
			if (ctx.computeOnClient(mc -> mc.gui.screen() != null || mc.isPaused())) throw new AssertionError("the game should go on");

			ctx.getInput().pressKey(MouseKey.DEFAULT_KEY);
			ctx.waitTick();
			expectGrabbed(ctx, true, "after pressing the key again");
		}
	}

	private static void expectGrabbed(ClientGameTestContext ctx, boolean expected, String when) {
		boolean grabbed = ctx.computeOnClient(mc -> mc.mouseHandler.isMouseGrabbed());
		if (grabbed != expected) throw new AssertionError(when + ": the mouse should be " + (expected ? "grabbed" : "free"));
	}
}
