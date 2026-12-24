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

	/** Uses it at most {@code count} times in one call. */
	static String use(ClientGameTestContext ctx, McpTestClient mcp, String item, BlockPos pos, int count) {
		return mcp.call(ctx, "use", target(item, pos, count));
	}

	static JsonObject target(String item, BlockPos pos, int count) {
		JsonObject o = target(item, pos);
		o.addProperty("count", count);
		return o;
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
