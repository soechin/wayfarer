package wayfarer.gametest;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.buildFrame;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;

/**
 * {@code find_places} tells what the player has used, whether the tools or the keys did it: chests with what was in them when they were closed, stations, beds and
 * portals. It is still known after the world was left and opened again, and forgotten when the block is gone.
 */
public class FindPlacesGameTest implements FabricClientGameTest {
	private static final BlockPos EAST = FLOOR.east();
	private static final String AT_FLOOR = " pos=" + text(FLOOR) + " dir=s dist=2";
	private static final Pattern AGO = Pattern.compile(" ago=(\\d+)s");
	private static final Pattern THERE = Pattern.compile("OK dim=minecraft:the_nether pos=(-?\\d+,-?\\d+,-?\\d+)");
	/** In seconds. Design choice: no scenario takes this long, and a time counted from the wrong moment would be longer, because the world is older. */
	private static final int JUST_NOW = 120;
	/** In ticks. Derived: a block that is gone is forgotten when that is seen for the second time, once a second. Some more for what goes on beside that. */
	private static final int FORGOTTEN = 50;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		check("ERR NOT_IN_WORLD | not in a world | hint=ask the user to open a world, then call get_status", mcp.call(ctx, "find_places"), "on the title screen");
		TestWorldSave save;
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			save = world.getWorldSave();
			TestServerContext server = world.getServer();
			BlockScene.build(ctx, server);
			check("OK n=0", mcp.call(ctx, "find_places"), "in a new world");
			saysWhatItCannotDo(ctx, mcp);
			remembersWhatTheChestToolLeaves(ctx, server, mcp);
			remembersAChestOpenedByHand(ctx, server, mcp);
			remembersALargeChestAsOne(ctx, server, mcp);
			remembersTheEnderChestOnce(ctx, server, mcp);
			remembersStations(ctx, server, mcp);
			remembersBeds(ctx, server, mcp);
			remembersBothEndsOfAPortal(ctx, server, mcp);
			confusesNoClicks(ctx, server, mcp);
			place(ctx, server, FLOOR, "chest");
			carry(ctx, server, 0, List.of("torch 3"));
			use(ctx, mcp, "put", "torch");
			GotoDriver.teleport(ctx, server, 0, FEET, 0);
			place(ctx, server, EAST, "barrel");
			open(ctx, EAST);
		}
		try (TestSingleplayerContext _ = ctx.worldBuilder().create()) {
			check("OK n=0", mcp.call(ctx, "find_places"), "in another world");
		}
		try (TestSingleplayerContext _ = save.open()) {
			check("OK n=1\n- chest" + AT_FLOOR + " chest_free=26 items=torch:3", find(ctx, mcp, "items", "torch"), "after opening the world again");
			check("OK n=1\n- barrel pos=" + text(EAST) + " dir=se dist=2 chest_free=27", find(ctx, mcp, "kinds", "barrel"), "after leaving the world with the barrel open");
		}
	}

	private static void saysWhatItCannotDo(ClientGameTestContext ctx, McpTestClient mcp) {
		JsonObject both = arguments("items", "torch");
		both.addProperty("kinds", "bed");
		check("ERR INVALID_ARGUMENT | items and kinds do not go together | hint=call find_places once for each", mcp.call(ctx, "find_places", both), "with both");
		check("ERR INVALID_ARGUMENT | there is no item torches" + BlockScene.NO_SUCH_ITEM, find(ctx, mcp, "items", "torch,torches"), "with a wrong item");
		check("ERR INVALID_ARGUMENT | there is no block beds | hint=write its id, such as crafting_table, or bed for every color", find(ctx, mcp, "kinds", "chest,beds"),
			"with a wrong block");
		check("OK n=0\nnot_found items=torch,dirt", find(ctx, mcp, "items", "minecraft:torch,torch,dirt"), "with items that are nowhere");
		check("OK n=0\nnot_found kinds=bed,oak_door", find(ctx, mcp, "kinds", "minecraft:bed,oak_door"), "with blocks that were not used");
	}

	private static void remembersWhatTheChestToolLeaves(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		carry(ctx, server, 0, List.of("cobblestone 64", "cobblestone 16", "torch 3"));
		use(ctx, mcp, "put", "cobblestone,torch");
		check("OK n=1\n- chest" + AT_FLOOR + " chest_free=24 items=cobblestone:80,torch:3", find(ctx, mcp, null, null), "after putting something in");
		use(ctx, mcp, "take", "torch");
		check("OK n=1\n- chest" + AT_FLOOR + " chest_free=25 items=cobblestone:80\nnot_found items=torch", find(ctx, mcp, "items", "cobblestone,torch"),
			"after taking something out");
		server.runCommand("setblock " + text(FLOOR).replace(',', ' ') + " air");
		ctx.waitFor(mc -> mc.level.getBlockState(FLOOR).isAir());
		expectForgotten(ctx, mcp, "when the chest is gone");
	}

	/** What is in it is what the player leaves, not what was there when it opened. */
	private static void remembersAChestOpenedByHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "barrel");
		open(ctx, FLOOR);
		check("OK n=0", find(ctx, mcp, null, null), "while it is open");
		server.runCommand("item replace block " + text(FLOOR).replace(',', ' ') + " container.5 with bread 7");
		ctx.waitFor(mc -> mc.player.containerMenu.getSlot(5).hasItem());
		close(ctx);
		check("OK n=1\n- barrel" + AT_FLOOR + " chest_free=26 items=bread:7", find(ctx, mcp, null, null), "after opening a barrel by hand");
		clear(ctx, server);
		expectForgotten(ctx, mcp, "when the barrel is gone");
	}

	private static void remembersALargeChestAsOne(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		placeAsGenerated(ctx, server, FLOOR, "chest[facing=north,type=left]");
		placeAsGenerated(ctx, server, EAST, "chest[facing=north,type=right]");
		carry(ctx, server, 0, List.of("dirt 3"));
		use(ctx, mcp, "put", "dirt");
		open(ctx, EAST);
		close(ctx);
		check("OK n=1\n- chest pos=" + text(EAST) + " other_half=" + text(FLOOR) + " dir=se dist=2 chest_free=53 items=dirt:3", find(ctx, mcp, null, null),
			"after using both halves");
		// The other half turns into a small chest, and nobody knows what of it all was in that.
		place(ctx, server, FLOOR, "air");
		expectForgotten(ctx, mcp, "when half of it is gone");
		clear(ctx, server);
	}

	private static void remembersTheEnderChestOnce(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "ender_chest");
		place(ctx, server, EAST, "ender_chest");
		open(ctx, FLOOR);
		close(ctx);
		carry(ctx, server, 0, List.of("diamond 2"));
		JsonObject put = target(EAST);
		put.addProperty("put", "diamond");
		expectOk(mcp.call(ctx, "chest", put));
		check("OK n=1\n- ender_chest pos=" + text(EAST) + " dir=se dist=2 chest_free=26 items=diamond:2", find(ctx, mcp, "kinds", "chest"), "after using two ender chests");
		clear(ctx, server);
		ctx.waitTicks(FORGOTTEN);
		check("OK n=1\n- ender_chest chest_free=26 items=diamond:2", find(ctx, mcp, "kinds", "chest"), "when both ender chests are gone");
	}

	private static void remembersStations(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "crafting_table");
		place(ctx, server, EAST, "blast_furnace");
		open(ctx, FLOOR);
		close(ctx);
		open(ctx, EAST);
		close(ctx);
		check("OK n=2\n- crafting_table" + AT_FLOOR + "\n- blast_furnace pos=" + text(EAST) + " dir=se dist=2\nnot_found kinds=anvil",
			find(ctx, mcp, "kinds", "anvil,furnace,crafting_table"), "after opening a table and a furnace");
		clear(ctx, server);
		ctx.waitTicks(FORGOTTEN);
		check("OK n=0\nnot_found kinds=furnace,crafting_table", find(ctx, mcp, "kinds", "furnace,crafting_table"), "when they are gone");
	}

	private static void remembersBeds(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("time set noon");
		ctx.waitFor(mc -> !mc.level.isDarkOutside());
		bed(ctx, server, 0, "red_bed");
		expectOk(mcp.call(ctx, "sleep", target(FLOOR)));
		String red = "- red_bed pos=" + text(FLOOR.south()) + " dir=s dist=3";
		check("OK n=1\n" + red + " spawn=true", find(ctx, mcp, "kinds", "bed"), "after using a bed by day");

		server.runCommand("gamerule advance_time true");
		server.runCommand("time set midnight");
		ctx.waitFor(mc -> mc.level.isDarkOutside());
		bed(ctx, server, 1, "blue_bed");
		expectOk(mcp.call(ctx, "sleep", target(EAST)));
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		check("OK n=2\n" + red + "\n- blue_bed pos=" + text(EAST.south()) + " dir=s dist=3 spawn=true", find(ctx, mcp, "kinds", "bed"), "after sleeping in another bed");
		losesTheSpawn(ctx, server, mcp, red);
		clear(ctx, server);
		ctx.waitTicks(FORGOTTEN);
		check("OK n=0\nnot_found kinds=bed", find(ctx, mcp, "kinds", "bed"), "when they are gone");
	}

	/** The beds stay, but there is no room beside them to come back to life. The player does so at the spawn of the world, which is on the floor, too. */
	private static void losesTheSpawn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String red) {
		server.runCommand("setworldspawn 0 " + FEET + " -3");
		server.runCommand("gamerule respawn_radius 0");
		server.runCommand("fill -3 " + FEET + " -1 3 " + (FEET + 3) + " 6 stone keep");
		server.runCommand("gamerule immediate_respawn true");
		server.runCommand("kill @a");
		ctx.waitFor(mc -> !mc.player.isDeadOrDying() && mc.player.getZ() < -2 && mc.player.getY() < FEET + 1);
		GotoDriver.teleport(ctx, server, 0, FEET, -3);
		takeEvents(ctx, mcp);
		check("OK n=2\n" + red.replace("dist=3", "dist=6") + "\n- blue_bed pos=" + text(EAST.south()) + " dir=s dist=6", find(ctx, mcp, "kinds", "bed"),
			"after the spawn was lost");
	}

	private static void bed(ClientGameTestContext ctx, TestServerContext server, int x, String id) {
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		// As generated, because half a bed does not stay.
		placeAsGenerated(ctx, server, FLOOR.east(x), id + "[facing=south,part=foot]");
		placeAsGenerated(ctx, server, FLOOR.east(x).south(), id + "[facing=south,part=head]");
	}

	private static void remembersBothEndsOfAPortal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		buildFrame(ctx, server);
		server.runCommand("fill 0 " + FEET + " 2 1 " + (FEET + 2) + " 2 nether_portal[axis=x]");
		ctx.waitFor(mc -> mc.level.getBlockState(EAST.above(2)).is(Blocks.NETHER_PORTAL));
		// Not its lowest block, which is the one that is told.
		Matcher there = THERE.matcher(mcp.call(ctx, "enter_portal", target(EAST)));
		if (!there.matches()) throw new AssertionError("enter_portal should lead to the nether, but was <" + there + ">");
		String inNether = there.group(1);
		String reply = find(ctx, mcp, "kinds", "portal");
		String first = "\n- nether_portal pos=" + text(FLOOR) + " dim=minecraft:overworld leads_to=minecraft:the_nether came_out=";
		if (!reply.startsWith("OK n=2\n- nether_portal pos=") || !reply.contains(first) || reply.indexOf(" leads_to=") != reply.lastIndexOf(" leads_to=")) {
			throw new AssertionError("find_places in the nether: both ends should be told, and only for the first where it leads, but was <" + reply + ">");
		}
		String lands = reply.substring(reply.indexOf(first) + first.length());
		check("OK n=2\n- nether_portal pos=" + lands, reply.substring(0, reply.indexOf(" dir=")), "where it lands is the other portal");
		near(inNether, lands);

		// Without a screen in between, because of the game rule. The client hears of the death before the next tick of the server, as it can over a fast connection,
		// and asks at once to come back. The server answers that first, so that it never tells that the player has no health left.
		server.runCommand("kill @a");
		Delivery.toClient();
		ctx.waitFor(mc -> mc.level.dimension().identifier().getPath().equals("overworld") && !mc.player.isDeadOrDying());
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		takeEvents(ctx, mcp);
		check("OK n=2\n- nether_portal" + AT_FLOOR + " leads_to=minecraft:the_nether came_out=" + lands + "\n- nether_portal pos=" + lands + " dim=minecraft:the_nether",
			find(ctx, mcp, "kinds", "portal"), "after dying in the other one, which does not lead to the spawn");
		clear(ctx, server);
		ctx.waitTicks(FORGOTTEN);
		check("OK n=1\n- nether_portal pos=" + lands + " dim=minecraft:the_nether", find(ctx, mcp, "kinds", "portal"), "when the first one is gone");
	}

	/** Two clicks before the server answers, as over a slow connection: the first chest opens, and the second one does not, because something is on it. */
	private static void confusesNoClicks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		place(ctx, server, FLOOR, "chest");
		place(ctx, server, EAST, "chest");
		place(ctx, server, EAST.above(), "stone");
		server.runCommand("item replace block " + text(FLOOR).replace(',', ' ') + " container.0 with bread 7");
		ctx.runOnClient(mc -> {
			for (BlockPos chest : List.of(FLOOR, EAST)) {
				mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(chest), Direction.NORTH, chest, false));
			}
		});
		waitForScreen(ctx);
		close(ctx);
		check("OK n=0\nnot_found items=bread", find(ctx, mcp, "items", "bread"), "after clicking on two chests at once");
		open(ctx, FLOOR);
		close(ctx);
		check("OK n=1\n- chest" + AT_FLOOR + " chest_free=26 items=bread:7", find(ctx, mcp, "items", "bread"), "after opening one of them alone");
		clear(ctx, server);
	}

	/** That both are in the same portal. */
	private static void near(String feet, String lands) {
		BlockPos one = pos(feet);
		BlockPos other = pos(lands);
		if (one.distManhattan(other) > 3) throw new AssertionError("the portal at " + lands + " should be the one where the player came out at " + feet);
	}

	private static BlockPos pos(String text) {
		String[] parts = text.split(",");
		return new BlockPos(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
	}

	/** Uses the block with the key, as the user does. */
	private static void open(ClientGameTestContext ctx, BlockPos pos) {
		GotoDriver.checkKeyboard(ctx, "before opening something by hand");
		ctx.getInput().lookAt(pos);
		ctx.waitFor(mc -> mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pos));
		ctx.getInput().pressKey(options -> options.keyUse);
		waitForScreen(ctx);
	}

	private static void waitForScreen(ClientGameTestContext ctx) {
		ctx.waitFor(mc -> mc.gui.screen() != null && mc.player.containerMenu.getStateId() != 0);
		// Nobody closes it within the tick in which it opens.
		ctx.waitTick();
	}

	private static void close(ClientGameTestContext ctx) {
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitFor(mc -> mc.gui.screen() == null);
		ctx.waitTicks(2);
	}

	/** @param action put or take */
	private static void use(ClientGameTestContext ctx, McpTestClient mcp, String action, String items) {
		JsonObject args = target(FLOOR);
		args.addProperty(action, items);
		expectOk(mcp.call(ctx, "chest", args));
	}

	/** The next reply, whichever it is, tells of the death of the player. */
	private static void takeEvents(ClientGameTestContext ctx, McpTestClient mcp) {
		expectOk(mcp.call(ctx, "get_status"));
	}

	private static void expectOk(String reply) {
		if (!reply.startsWith("OK ")) throw new AssertionError("before find_places: was <" + reply + ">");
	}

	private static void expectForgotten(ClientGameTestContext ctx, McpTestClient mcp, String when) {
		ctx.waitTicks(FORGOTTEN);
		check("OK n=0", find(ctx, mcp, null, null), when);
	}

	/** The reply without the times, each of which has to be short. */
	private static String find(ClientGameTestContext ctx, McpTestClient mcp, String name, String value) {
		String reply = mcp.call(ctx, "find_places", name == null ? new JsonObject() : arguments(name, value));
		AGO.matcher(reply).results().map(ago -> Integer.parseInt(ago.group(1))).filter(ago -> ago > JUST_NOW).findAny().ifPresent(_ -> {
			throw new AssertionError("find_places: it should all be just now, but was <" + reply + ">");
		});
		return AGO.matcher(reply).replaceAll("");
	}

	private static JsonObject arguments(String name, String value) {
		JsonObject args = new JsonObject();
		args.addProperty(name, value);
		return args;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("find_places " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
