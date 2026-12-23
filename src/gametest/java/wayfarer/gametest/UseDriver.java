package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;

/** What the {@code use} scenarios share: the arguments, the call, and checking the reply. */
final class UseDriver {
	private UseDriver() {
	}

	static String use(ClientGameTestContext ctx, McpTestClient mcp, String item, BlockPos pos) {
		return mcp.call(ctx, "use", target(item, pos));
	}

	static JsonObject target(String item, BlockPos pos) {
		JsonObject o = BlockScene.target(pos);
		o.addProperty("item", item);
		return o;
	}

	static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("use " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
