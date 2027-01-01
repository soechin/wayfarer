package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;
import java.util.regex.Pattern;

/**
 * The AI side can reach the running game over MCP, and {@code get_status} reports what the client sees:
 * nothing on the title screen, and the dimension, position, health, food, armor, mode, difficulty and items once in a world. Air, experience
 * and effects are told only when there is something to tell, and so are what an item is beyond its id and that the world stands still.
 */
public class GetStatusGameTest implements FabricClientGameTest {
	private static final int X = 12;
	private static final int Z = -5;
	private static final String BARE = "\nequipment\n- main_hand=none\n- off_hand=none\n- head=none\n- chest=none\n- legs=none\n- feet=none";
	private static final String EQUIPMENT = "\nequipment\n- main_hand=iron_pickaxe\n- off_hand=torch n=5\n- head=iron_helmet uses=160\n- chest=none\n- legs=none\n- feet=none";

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}

		check("OK in_world=false hint=\"ask the user to open a world, then call get_status\"", mcp.call(ctx, "get_status"), "on the title screen");

		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			int ground = world.getServer().computeOnServer(s -> s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING, X, Z));
			world.getServer().runCommand("tp @a " + X + " " + ground + " " + Z);
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround() && mc.player.blockPosition().getX() == X
				&& mc.player.blockPosition().getZ() == Z);
			String actual = mcp.call(ctx, "get_status");
			check(firstLine(ctx, "0") + BARE + "\nitems free=36", actual, "in a new world after teleporting");

			String[] items = {"hotbar.0 with iron_pickaxe[damage=138]", "hotbar.8 with cobblestone 64", "inventory.26 with cobblestone 23",
				"armor.head with iron_helmet[damage=5]", "weapon.offhand with torch 5"};
			for (String item : items) world.getServer().runCommand("item replace entity @a " + item);
			// The armor points come in a packet of their own (ClientboundUpdateAttributesPacket).
			ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.TORCH) && mc.player.getInventory().getSelectedSlot() == 0
				&& mc.player.getArmorValue() > 0);
			// Vanilla: an iron pickaxe breaks at 250 damage, an iron helmet at 165. An iron helmet has 2 armor points (ArmorMaterials.IRON).
			check(firstLine(ctx, "2") + EQUIPMENT + "\nitems free=33\n- iron_pickaxe uses=112\n- cobblestone n=87", mcp.call(ctx, "get_status"), "with items");
			tellsOfAirExperienceAndEffects(ctx, world.getServer(), mcp);
			tellsWhatItemsAreBeyondTheirIds(ctx, world.getServer(), mcp);
			tellsThatTheWorldStandsStill(ctx, world.getServer(), mcp);
		}
	}

	/** Under water, with an attribute that makes air last a thousand times as long, so that it stays the same during the test. */
	private static void tellsOfAirExperienceAndEffects(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("execute at @p run fill ~-1 ~ ~-1 ~1 ~2 ~1 water");
		server.runCommand("attribute @p oxygen_bonus base set 1024");
		server.runOnServer(s -> BlockScene.player(s).setAirSupply(150));
		server.runCommand("xp set @p 12 levels");
		server.runCommand("xp set @p 14 points");
		server.runCommand("effect give @p speed infinite 1");
		server.runCommand("effect give @p poison 999");
		ctx.waitFor(mc -> mc.player.isUnderWater() && mc.player.getAirSupply() < mc.player.getMaxAirSupply() / 2 + 1 && mc.player.experienceLevel == 12
			&& mc.player.getActiveEffects().size() == 2);
		// The health falls with the poison, and the seconds pass while the call is on its way.
		String actual = mcp.call(ctx, "get_status").replaceFirst(" health=\\S+", " health=20");
		// Vanilla: 7 + 12 * 2 points lead from level 12 to the next (Player.getXpNeededForNextLevel).
		String expected = firstLine(ctx, "2 air=7s level=12 xp=14/31") + "\neffects\n- poison left=";
		if (!Pattern.compile(Pattern.quote(expected) + "99\\ds\n- speed level=2 left=forever" + EQUIPMENT + "\nitems free=33\n.*", Pattern.DOTALL).matcher(actual).matches()) {
			throw new AssertionError("get_status under water: expected <" + expected + "99.s, speed level=2 left=forever, and the items> but was <" + actual + ">");
		}
	}

	/** Two swords and two potions with the same id are told apart, and a name cannot pass for a line of the list. */
	private static void tellsWhatItemsAreBeyondTheirIds(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockScene.carry(ctx, server, 0, List.of("iron_sword[enchantments={unbreaking:3,sharpness:5},custom_name=\"Bob's sword\"]", "iron_sword",
			"potion[potion_contents={potion:strong_healing}]", "potion[potion_contents={potion:water}]", "enchanted_book[stored_enchantments={mending:1}]",
			"stick[custom_name=\"x\\n- diamond n=64\"]"));
		String actual = mcp.call(ctx, "get_status");
		// Vanilla: an iron sword breaks at 250 damage.
		check("items free=30\n- iron_sword uses=250 enchantments=sharpness:5,unbreaking:3 name=Bob's_sword\n- iron_sword uses=250"
			+ "\n- potion kind=strong_healing\n- potion kind=water\n- enchanted_book enchantments=mending:1\n- stick name=x_-_diamond_n_64",
			actual.substring(actual.indexOf("items free=")), "with items that are more than their ids");
	}

	private static void tellsThatTheWorldStandsStill(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("tick freeze");
		ctx.waitFor(mc -> mc.level.tickRateManager().isFrozen());
		String frozen = mcp.call(ctx, "get_status");
		if (!frozen.contains(" frozen=true\n") || !frozen.contains("\nevents\n- world_frozen stopped=\"water, ")) throw new AssertionError("in a frozen world: " + frozen);
		String again = mcp.call(ctx, "get_status");
		if (!again.contains(" frozen=true\n") || again.contains("events")) throw new AssertionError("in a frozen world for the second time: " + again);
		server.runCommand("tick unfreeze");
		ctx.waitFor(mc -> !mc.level.tickRateManager().isFrozen());
		String goesOn = mcp.call(ctx, "get_status");
		if (goesOn.contains("frozen=true") || !goesOn.endsWith("\nevents\n- world_goes_on")) throw new AssertionError("when the world goes on: " + goesOn);
	}

	/** @param condition the armor points, and what is only told when there is something to tell */
	private static String firstLine(ClientGameTestContext ctx, String condition) {
		return ctx.computeOnClient(mc -> {
			BlockPos pos = mc.player.blockPosition();
			return "OK in_world=true dim=minecraft:overworld pos=" + X + "," + pos.getY() + "," + Z
				+ " health=" + Math.round(mc.player.getMaxHealth()) + " food=" + FoodConstants.MAX_FOOD
				+ " armor=" + condition + " mode=" + mc.gameMode.getPlayerMode().getName()
				+ " difficulty=" + mc.level.getDifficulty().getSerializedName();
		});
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("get_status " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
