package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.Items;

import java.util.List;

import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.target;

/** Whichever block a tool has open, the AI hears of an item that the player picks up in the moment in which the screen closes. */
public class ClosedScreenGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			CraftGameTest.unlock(ctx, server, "wooden_pickaxe");
			knowsWhatWasFound(ctx, server, mcp, "chest", "chest", target(FLOOR), List.of("cobblestone 5"), "cobblestone 5");
			JsonObject pickaxe = new JsonObject();
			pickaxe.addProperty("item", "wooden_pickaxe");
			knowsWhatWasFound(ctx, server, mcp, "craft", "crafting_table", pickaxe, List.of("oak_planks 4", "stick 2"), "oak_planks 1, wooden_pickaxe 1");
			knowsWhatWasFound(ctx, server, mcp, "smelt", "furnace", target(FLOOR), List.of("cobblestone 5"), "cobblestone 5");
			JsonObject sword = target(FLOOR);
			sword.addProperty("item", "iron_sword");
			knowsWhatWasFound(ctx, server, mcp, "enchant", "enchanting_table", sword, List.of("iron_sword"), "iron_sword 1");
		}
	}

	/** @param after what the player carries then besides the apple that they find */
	private static void knowsWhatWasFound(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool, String block,
			JsonObject arguments, List<String> carried, String after) {
		place(ctx, server, FLOOR, block);
		carry(ctx, server, 0, carried);
		server.runOnServer(_ -> SlowServer.findWhenClosing(Items.APPLE.getDefaultInstance()));
		String reply = mcp.call(ctx, tool, arguments);
		if (!reply.startsWith("OK ")) throw new AssertionError(tool + " should have worked, but answered <" + reply + ">");
		expectCarried(ctx, server, "apple 1, " + after, "after picking up an apple while the screen of the " + block + " closed");
		clear(ctx, server);
	}
}
