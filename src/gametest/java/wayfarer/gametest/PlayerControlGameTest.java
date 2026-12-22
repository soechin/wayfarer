package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.ClientInput;
import wayfarer.client.control.Action;
import wayfarer.client.control.PlayerControl;
import wayfarer.core.control.Control;
import wayfarer.core.result.ToolResult;

/** A bug in an action ends that action and gives the keyboard back; the player's game goes on. */
public class PlayerControlGameTest implements FabricClientGameTest {
	/** An action that fails in its first tick. */
	private record Broken(ClientInput input) implements Action {
		@Override
		public String doing() {
			return "failing";
		}

		@Override
		public int maxTicks() {
			return 1;
		}

		@Override
		public ToolResult tick() {
			throw new IllegalStateException("a bug");
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			throw new AssertionError("nothing interrupts it, but was " + why);
		}
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		try (TestSingleplayerContext _ = ctx.worldBuilder().create()) {
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround());
			PlayerControl control = ctx.computeOnClient(_ -> new PlayerControl(new Control()));
			var done = ctx.computeOnClient(mc -> control.start(mc.player, new Broken(new ClientInput())).done());
			ctx.waitTicks(2);
			if (!done.isCompletedExceptionally()) throw new AssertionError("the caller should get the exception of a broken action");
			GotoDriver.checkKeyboard(ctx, "after a broken action");
			ToolResult unavailable = ctx.computeOnClient(_ -> control.unavailable());
			if (unavailable != null) throw new AssertionError("the next action should be able to start, but: " + unavailable.text());
		}
	}
}
