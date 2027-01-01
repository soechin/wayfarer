package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.stream.Collectors;

import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.target;

/** The next reply tells when what the player wears or holds is wearing out, at 20 and 10 % of its uses and then at each percent less. */
public class WearNewsGameTest implements FabricClientGameTest {
	private static final String NEXT = " hint=\"before uses= is 0, repair it with anvil or get another one\"";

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
			tellsOfArmorAtEachStep(ctx, server, mcp);
			tellsNothingOfArmorThatIsChanged(ctx, server, mcp);
			tellsOfTheToolInHand(ctx, server, mcp);
		}
	}

	private static void tellsOfArmorAtEachStep(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		// Vanilla: an iron helmet breaks at 165 damage.
		wear(ctx, server, "iron_helmet[damage=131]", 34);
		check("", news(mcp.call(ctx, "get_status")), "with more than 20 %");
		hurt(ctx, server, 33);
		check("- wearing_out item=iron_helmet uses=33 slot=head" + NEXT, news(mcp.call(ctx, "get_status")), "with 20 %");
		hurt(ctx, server, 32);
		check("", news(mcp.call(ctx, "get_status")), "with less than 20 %");
		wear(ctx, server, "iron_helmet[damage=148]", 17);
		check("", news(mcp.call(ctx, "get_status")), "with more than 10 %");
		hurt(ctx, server, 16);
		check("- wearing_out item=iron_helmet uses=16 slot=head" + NEXT, news(mcp.call(ctx, "get_status")), "with less than 10 %");
		hurt(ctx, server, 15);
		hurt(ctx, server, 14);
		check("- wearing_out item=iron_helmet uses=14 slot=head" + NEXT, news(mcp.call(ctx, "get_surroundings")), "after being hurt twice");
	}

	/** The old helmet comes to where the new one was, which is in hand. */
	private static void tellsNothingOfArmorThatIsChanged(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("iron_helmet"));
		wear(ctx, server, "iron_helmet[damage=160]", 5);
		JsonObject helmet = new JsonObject();
		helmet.addProperty("item", "iron_helmet");
		check("OK head=iron_helmet uses=165 took_off=iron_helmet", mcp.call(ctx, "equip", helmet), "when it was changed for a new one");
	}

	private static void tellsOfTheToolInHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// Vanilla: a stone pickaxe breaks at 131 damage. The other one is not in use.
		carry(ctx, server, 0, List.of("stone_pickaxe[damage=128]", "stone_axe[damage=128]"));
		check("- wearing_out item=stone_pickaxe uses=3 slot=main_hand" + NEXT, news(mcp.call(ctx, "get_status")), "with a worn-out pickaxe in hand");
		place(ctx, server, FRONT, "stone");
		String told = news(mcp.call(ctx, "break_block", target(FRONT)));
		ctx.waitFor(mc -> uses(mc.player.getMainHandItem()) == 2);
		// The server can tell of the pickaxe a moment after the block.
		told += news(mcp.call(ctx, "get_status"));
		check("- wearing_out item=stone_pickaxe uses=2 slot=main_hand" + NEXT, told, "after breaking a block");
	}

	/**
	 * Takes one use of the armor. A cactus, because it does not push the player off the floor. Vanilla only lets more damage through for a
	 * moment after it ({@code damageCooldownTime}).
	 */
	private static void hurt(ClientGameTestContext ctx, TestServerContext server, int usesLeft) {
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().damageCooldownTime = 0);
		server.runCommand("damage @p 1 minecraft:cactus");
		awaitWorn(ctx, usesLeft);
	}

	private static void wear(ClientGameTestContext ctx, TestServerContext server, String helmet, int usesLeft) {
		server.runCommand("item replace entity @a armor.head with " + helmet);
		awaitWorn(ctx, usesLeft);
	}

	private static void awaitWorn(ClientGameTestContext ctx, int usesLeft) {
		ctx.waitFor(mc -> uses(mc.player.getItemBySlot(EquipmentSlot.HEAD)) == usesLeft);
		ctx.waitTick();
	}

	private static int uses(ItemStack item) {
		return item.getMaxDamage() - item.getDamageValue();
	}

	/** The lines about what wears out, without other events. */
	private static String news(String reply) {
		if (!reply.startsWith("OK")) throw new AssertionError("expected a success but was <" + reply + ">");
		return reply.lines().filter(line -> line.startsWith("- wearing_out")).collect(Collectors.joining("\n"));
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError(when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
