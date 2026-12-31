package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.world.Carried;

import java.util.Collections;
import java.util.List;

import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;

/** The next reply tells once when the last empty slot is gone, but not when the inventory was full already on coming somewhere. */
public class InventoryFullGameTest implements FabricClientGameTest {
	/** How a reply ends that tells it. */
	static final String FULL = "\nevents\n- inventory_full hint=\"make room with drop, chest or place_block\"";

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		TestWorldSave save;
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			save = world.getWorldSave();
			var server = world.getServer();
			build(ctx, server);
			carry(ctx, server, 0, Collections.nCopies(Inventory.INVENTORY_SIZE - 1, "cobblestone 64"));
			awaitFree(ctx, 1);
			expectNoEvent(ctx, mcp, "with one empty slot");
			fillTheLastSlot(ctx, server);
			expectEvent(ctx, mcp, "with the last slot filled");
			expectNoEvent(ctx, mcp, "when nothing has changed since");
			learnLate(ctx);
			expectNoEvent(ctx, mcp, "when the server says only after a while what is in a full inventory");

			JsonObject stick = new JsonObject();
			stick.addProperty("item", "stick");
			String reply = mcp.call(ctx, "drop", stick);
			if (!reply.endsWith(" left=0 free=1")) throw new AssertionError("after making room there should be no event, but was <" + reply + ">");
			fillTheLastSlot(ctx, server);
			expectEvent(ctx, mcp, "with the last slot filled again");
			GotoDriver.teleportAboveTheNether(ctx, server, 0, 0);
			expectNoEvent(ctx, mcp, "after coming to another dimension with a full inventory");

			// The world is left while there is an event that no reply has told yet.
			server.runCommand("clear @a stick");
			awaitFree(ctx, 1);
			fillTheLastSlot(ctx, server);
		}
		try (TestSingleplayerContext _ = save.open()) {
			awaitFree(ctx, 0);
			expectNoEvent(ctx, mcp, "after entering a world with a full inventory");
		}
	}

	/**
	 * A player who comes into a world or another dimension has nothing until the server says what they carry. From a server that is far away
	 * that can take some ticks, but here it comes in the same one. So this does to the client what it does then
	 * ({@code ClientPacketListener.handleContainerContent}).
	 */
	private static void learnLate(ClientGameTestContext ctx) {
		List<ItemStack> carried = ctx.computeOnClient(mc -> List.copyOf(mc.player.inventoryMenu.getItems()));
		ctx.runOnClient(mc -> mc.player.inventoryMenu.initializeContents(0, Collections.nCopies(carried.size(), ItemStack.EMPTY), ItemStack.EMPTY));
		awaitFree(ctx, Inventory.INVENTORY_SIZE);
		ctx.runOnClient(mc -> mc.player.inventoryMenu.initializeContents(1, carried, ItemStack.EMPTY));
		awaitFree(ctx, 0);
	}

	private static void fillTheLastSlot(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("give @a stick");
		awaitFree(ctx, 0);
	}

	/** One tick more, because the inventory is looked at once a tick. */
	private static void awaitFree(ClientGameTestContext ctx, int slots) {
		ctx.waitFor(mc -> mc.player != null && Carried.free(mc.player) == slots);
		ctx.waitTick();
	}

	private static void expectEvent(ClientGameTestContext ctx, McpTestClient mcp, String when) {
		String reply = mcp.call(ctx, "get_status");
		if (!reply.startsWith("OK ") || !reply.endsWith(FULL)) throw new AssertionError(when + ": the event should be at the end of <" + reply + ">");
	}

	private static void expectNoEvent(ClientGameTestContext ctx, McpTestClient mcp, String when) {
		String reply = mcp.call(ctx, "get_status");
		if (!reply.startsWith("OK ") || reply.contains("inventory_full")) throw new AssertionError(when + ": there should be no event in <" + reply + ">");
	}
}
