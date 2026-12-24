package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.UseDriver.check;
import static wayfarer.gametest.UseDriver.use;

/** {@code use} with what makes another block of one in a real world: hoes, axes, shovels, honeycomb and shears. */
public class UseToolsGameTest implements FabricClientGameTest {
	/** A block of the floor, with nothing on it. */
	private static final BlockPos GROUND = FLOOR.below();
	private static final String GROUND_TEXT = text(GROUND);
	private static final String FLOOR_TEXT = text(FLOOR);
	private static final String HOE = " | hint=a hoe makes farmland of dirt, grass_block and dirt_path, and dirt of coarse_dirt and rooted_dirt";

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
			carry(ctx, server, 0, List.of("stick", "stone_hoe", "iron_axe", "wooden_shovel", "honeycomb 2"));
			// With it, vanilla does nothing to a block unless the player sneaks.
			server.runCommand("item replace entity @a weapon.offhand with shield");
			ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD));
			turnsTheGround(ctx, server, mcp);
			leavesTheGround(ctx, server, mcp);
			changesWhatStandsThere(ctx, server, mcp);
			carvesAPumpkin(ctx, server, mcp);
			putsOutACampfire(ctx, server, mcp);
		}
	}

	private static void turnsTheGround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		turns(ctx, server, mcp, "stone_hoe", "dirt", "farmland[moisture=0]");
		turns(ctx, server, mcp, "stone_hoe", "coarse_dirt", "dirt");
		turns(ctx, server, mcp, "wooden_shovel", "grass_block", "dirt_path");
		int worn = server.computeOnServer(s -> BlockScene.player(s).getInventory().getItem(1).getDamageValue());
		if (worn != 2) throw new AssertionError("the hoe should have been used twice, but was " + worn + " times");
	}

	private static void turns(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool, String ground, String into) {
		place(ctx, server, GROUND, ground);
		check("OK used=" + tool + " pos=" + GROUND_TEXT + " now=" + into, use(ctx, mcp, tool, GROUND), "on " + ground);
		expectOnServer(server, GROUND, BlockScene.withoutDetails(into), "after " + tool + " on " + ground);
	}

	private static void leavesTheGround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, GROUND, "stone");
		check("ERR NOT_ALLOWED | stone_hoe does nothing to stone at " + GROUND_TEXT + HOE, use(ctx, mcp, "stone_hoe", GROUND), "on stone");
		place(ctx, server, GROUND, "dirt");
		place(ctx, server, FLOOR, "short_grass");
		check("ERR NOT_ALLOWED | stone_hoe does nothing to dirt at " + GROUND_TEXT + " with short_grass at " + FLOOR_TEXT + " on it"
			+ " | hint=break that first, or pick another block", use(ctx, mcp, "stone_hoe", GROUND), "under grass");
		BlockScene.placeAsGenerated(ctx, server, FLOOR, "water");
		check("ERR NOT_ALLOWED | wooden_shovel does nothing to dirt at " + GROUND_TEXT + " with water at " + FLOOR_TEXT + " on it"
			+ " | hint=pick another block", use(ctx, mcp, "wooden_shovel", GROUND), "under water");
		clear(ctx, server);
		BlockPos overhead = new BlockPos(0, FEET + 2, 0);
		place(ctx, server, overhead, "dirt");
		check("ERR CANNOT_REACH | stone_hoe does nothing to the bottom of dirt at " + text(overhead) + ", and you see too little of its other sides"
			+ " | hint=go where you see its top", use(ctx, mcp, "stone_hoe", overhead), "from below");
		place(ctx, server, overhead, "oak_log");
		check("OK used=iron_axe pos=" + text(overhead) + " now=stripped_oak_log[axis=y]", use(ctx, mcp, "iron_axe", overhead), "from below");
		clear(ctx, server);
	}

	private static void changesWhatStandsThere(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String copper = "OK used=iron_axe pos=" + FLOOR_TEXT + " now=";
		place(ctx, server, FLOOR, "oak_log[axis=x]");
		check(copper + "stripped_oak_log[axis=x]", use(ctx, mcp, "iron_axe", FLOOR), "on a log");
		place(ctx, server, FLOOR, "waxed_exposed_copper");
		check(copper + "exposed_copper", use(ctx, mcp, "iron_axe", FLOOR), "on wax");
		check(copper + "copper_block", use(ctx, mcp, "iron_axe", FLOOR), "on rust");
		check("ERR NOT_ALLOWED | iron_axe does nothing to copper_block at " + FLOOR_TEXT
			+ " | hint=an axe strips logs and wood, and takes wax or one step of rust off copper", use(ctx, mcp, "iron_axe", FLOOR), "on clean copper");
		check("OK used=honeycomb pos=" + FLOOR_TEXT + " now=waxed_copper_block left=1", use(ctx, mcp, "honeycomb", FLOOR), "on copper");
		check("ERR NOT_ALLOWED | honeycomb does nothing to waxed_copper_block at " + FLOOR_TEXT + " | hint=honeycomb waxes copper that has no wax yet",
			use(ctx, mcp, "honeycomb", FLOOR), "on wax");
		expectOnServer(server, FLOOR, "waxed_copper_block", "after wax");
		expectCarried(ctx, server, "honeycomb 1, iron_axe 1, stick 1, stone_hoe 1, wooden_shovel 1", "in the end");
		clear(ctx, server);
	}

	/** Vanilla does so only for a player who does not sneak. The one here did right before. */
	private static void carvesAPumpkin(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "shears", "wooden_shovel"));
		place(ctx, server, FLOOR, "pumpkin");
		check("OK used=shears pos=" + FLOOR_TEXT + " now=carved_pumpkin[facing=north] drops=pumpkin_seeds", use(ctx, mcp, "shears", FLOOR), "on a pumpkin");
		expectOnServer(server, FLOOR, "carved_pumpkin", "after shears");
		// They come out of the side that was clicked on, so the player picks them up at once.
		ctx.waitFor(mc -> BlockScene.count(mc.player, "pumpkin_seeds") == 4);
		check("ERR NOT_ALLOWED | shears does nothing to carved_pumpkin at " + FLOOR_TEXT + " | hint=shears carve a pumpkin, and take the wool of a sheep",
			use(ctx, mcp, "shears", FLOOR), "on a carved pumpkin");
		clear(ctx, server);
	}

	private static void putsOutACampfire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "campfire");
		check("OK used=wooden_shovel pos=" + FLOOR_TEXT + " now=campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]", use(ctx, mcp, "wooden_shovel", FLOOR),
			"on a campfire");
		check("ERR NOT_ALLOWED | wooden_shovel does nothing to campfire at " + FLOOR_TEXT
			+ " | hint=a shovel makes dirt_path of grass_block, dirt, coarse_dirt, rooted_dirt, podzol and mycelium, and puts out a campfire that burns",
			use(ctx, mcp, "wooden_shovel", FLOOR), "on a campfire that does not burn");
		clear(ctx, server);
	}
}
