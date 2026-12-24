package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The AI side can reach the running game over MCP, and {@code get_status} reports what the client sees:
 * nothing on the title screen, and the dimension, position, health, food, armor, mode, difficulty and items once in a world.
 */
public class GetStatusGameTest implements FabricClientGameTest {
	private static final int X = 12;
	private static final int Z = -5;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}

		check("OK in_world=false", mcp.call(ctx, "get_status"), "on the title screen");

		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			int ground = world.getServer().computeOnServer(s -> s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING, X, Z));
			world.getServer().runCommand("tp @a " + X + " " + ground + " " + Z);
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround() && mc.player.blockPosition().getX() == X
				&& mc.player.blockPosition().getZ() == Z);
			String actual = mcp.call(ctx, "get_status");
			check(firstLine(ctx, 0) + "\nitems free=36", actual, "in a new world after teleporting");

			String[] items = {"hotbar.0 with iron_pickaxe[damage=138]", "hotbar.8 with cobblestone 64", "inventory.26 with cobblestone 23",
				"armor.head with iron_helmet[damage=5]", "weapon.offhand with torch 5"};
			for (String item : items) world.getServer().runCommand("item replace entity @a " + item);
			// The armor points come in a packet of their own (ClientboundUpdateAttributesPacket).
			ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.TORCH) && mc.player.getInventory().getSelectedSlot() == 0
				&& mc.player.getArmorValue() > 0);
			// Vanilla: an iron pickaxe breaks at 250 damage, an iron helmet at 165. An iron helmet has 2 armor points (ArmorMaterials.IRON).
			check(firstLine(ctx, 2) + "\nitems free=33\n- iron_pickaxe uses=112 in_hand=true\n- cobblestone n=87\n- torch n=5 offhand=true"
				+ "\n- iron_helmet uses=160 worn=true", mcp.call(ctx, "get_status"), "with items");
		}
	}

	private static String firstLine(ClientGameTestContext ctx, int armor) {
		return ctx.computeOnClient(mc -> {
			BlockPos pos = mc.player.blockPosition();
			return "OK in_world=true dim=minecraft:overworld pos=" + X + "," + pos.getY() + "," + Z
				+ " health=" + Math.round(mc.player.getMaxHealth()) + " food=" + FoodConstants.MAX_FOOD
				+ " armor=" + armor + " mode=" + mc.gameMode.getPlayerMode().getName()
				+ " difficulty=" + mc.level.getDifficulty().getSerializedName();
		});
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("get_status " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
