package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;

/** What the {@code goto} scenarios share: placing the player, the arguments, and checking the reply. */
final class GotoDriver {
	private GotoDriver() {
	}

	/**
	 * Puts the player in the middle of the block and waits until the client has them standing there and knows the block
	 * below: the player's position can arrive before blocks that were placed just now.
	 */
	static void teleport(ClientGameTestContext ctx, TestServerContext server, int x, int y, int z) {
		server.runCommand("tp @a " + (x + 0.5) + " " + y + " " + (z + 0.5));
		BlockPos feet = new BlockPos(x, y, z);
		ctx.waitFor(mc -> mc.player != null && mc.player.onGround() && mc.player.blockPosition().equals(feet)
			&& !mc.level.getBlockState(feet.below()).isAir());
	}

	static JsonObject target(int x, int y, int z) {
		JsonObject o = target(x, z);
		o.addProperty("y", y);
		return o;
	}

	/** A target at any height. */
	static JsonObject target(int x, int z) {
		JsonObject o = new JsonObject();
		o.addProperty("x", x);
		o.addProperty("z", z);
		return o;
	}

	static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("goto " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}

	static void checkStart(String prefix, String actual, String when) {
		if (!actual.startsWith(prefix)) throw new AssertionError("goto " + when + ": expected <" + prefix + "...> but was <" + actual + ">");
	}

	static void checkKeyboard(ClientGameTestContext ctx, String when) {
		if (!ctx.computeOnClient(mc -> mc.player.input instanceof KeyboardInput)) throw new AssertionError(when + ": the keyboard should be back");
	}
}
