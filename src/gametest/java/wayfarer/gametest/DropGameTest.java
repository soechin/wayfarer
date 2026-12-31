package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** drop throws items to where the player does not pick them up again, also out of what they have dug, or says why it does not. */
public class DropGameTest implements FabricClientGameTest {
	/** Inside a hill of stone: a tunnel, a stairway up and a hole, each with its closed end at z=0, where the player stands. */
	private static final int TUNNEL = 10;
	private static final int STAIRWAY = 14;
	private static final int HOLE = 18;
	private static final int LENGTH = 7;
	/** Longer than the 40 ticks after which vanilla lets the player pick up what they have thrown. */
	private static final int UNTIL_PICKED_UP = 60;
	/** How far from the middle of the block that the reply names the items may lie: chance makes each throw a little different. */
	private static final double NEAR = 1.5;
	private static final Pattern POS = Pattern.compile(" pos=(-?\\d+),(-?\\d+),(-?\\d+) ");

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
			buildHill(server);
			throwsOutOfATunnel(ctx, server, mcp);
			throwsUpAStairway(ctx, server, mcp);
			picksUpMoreOfItAtOnce(ctx, server, mcp);
			keepsItInAHole(ctx, server, mcp);
			keepsItOnAHorse(ctx, server, mcp);
			throwsIntoLava(ctx, server, mcp);
			dropsTheWorstTool(ctx, server, mcp);
			saysWhatCannotBeDropped(ctx, server, mcp);
		}
	}

	private static void buildHill(TestServerContext server) {
		server.runCommand("fill " + (TUNNEL - 2) + " " + Y + " -2 " + (HOLE + 2) + " " + (FEET + LENGTH + 4) + " " + (LENGTH + 2) + " stone");
		server.runCommand("fill " + TUNNEL + " " + FEET + " 0 " + TUNNEL + " " + (FEET + 1) + " " + LENGTH + " air");
		for (int step = 0; step <= LENGTH; step++) {
			server.runCommand("fill " + STAIRWAY + " " + (FEET + step) + " " + step + " " + STAIRWAY + " " + (FEET + step + 2) + " " + step + " air");
		}
		server.runCommand("fill " + HOLE + " " + FEET + " 0 " + HOLE + " " + (FEET + 1) + " 0 air");
	}

	/** Facing the closed end, so that what is thrown ahead would come back. */
	private static void standIn(ClientGameTestContext ctx, TestServerContext server, int x) {
		GotoDriver.teleport(ctx, server, x, FEET, 0);
		ctx.runOnClient(mc -> mc.player.setYRot(180));
	}

	private static void throwsOutOfATunnel(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		standIn(ctx, server, TUNNEL);
		carry(ctx, server, 0, List.of("cobblestone 64", "dirt 3", "cobblestone 10", "cobblestone 64"));
		String reply = drop(ctx, mcp, arguments("minecraft:cobblestone", 80));
		check("OK dropped=cobblestone n=80 left=58 free=34", withoutPos(reply), "in a tunnel");
		expectLying(ctx, server, "cobblestone", 80, reply, "in a tunnel");
		expectCarried(ctx, server, "cobblestone 58, dirt 3", "after a part was dropped in a tunnel");

		reply = drop(ctx, mcp, arguments("cobblestone"));
		check("OK dropped=cobblestone n=58 left=0 free=35", withoutPos(reply), "without a number");
		expectLying(ctx, server, "cobblestone", 138, reply, "without a number");
		expectCarried(ctx, server, "dirt 3", "after all was dropped");
		checkKeyboard(ctx, "after dropping items");
	}

	/** Whether it stays there is left to chance, so only that it is thrown there. */
	private static void throwsUpAStairway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		standIn(ctx, server, STAIRWAY);
		carry(ctx, server, 0, List.of("cobblestone 64"));
		check("OK dropped=cobblestone n=64 pos=" + STAIRWAY + "," + (FEET + 2) + ",2 left=0 free=36", drop(ctx, mcp, arguments("cobblestone")),
			"below a stairway");
	}

	/**
	 * The player stands on more of it, for which there was no room before. In the real game, a frame that takes longer than a tick brings both to the
	 * client between two of its ticks: that the slot was empty, and that it is full again. Here the server hears of the click and lets the player pick
	 * up what lies there in one go, so that no tick of the client can come between, however fast the game runs.
	 */
	private static void picksUpMoreOfItAtOnce(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		standIn(ctx, server, TUNNEL);
		carry(ctx, server, 0, Collections.nCopies(Inventory.INVENTORY_SIZE, "cobblestone 64"));
		server.runCommand("summon item " + (TUNNEL + 0.5) + " " + FEET + " 0.5 {Item:{id:\"minecraft:cobblestone\",count:64}}");
		ctx.waitFor(mc -> !mc.level.getEntities(mc.player, mc.player.getBoundingBox()).isEmpty());
		server.runOnServer(_ -> SlowServer.holdFrom(_ -> true));
		var dropping = mcp.send("drop", arguments("cobblestone", 64));
		while (!server.computeOnServer(_ -> SlowServer.holds())) ctx.waitTick();
		server.runOnServer(s -> {
			SlowServer.goOn();
			ServerPlayer player = player(s);
			player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox()).forEach(item -> item.playerTouch(player));
			player.containerMenu.broadcastChanges();
		});
		check("OK dropped=cobblestone n=64 left=2304 free=0" + InventoryFullGameTest.FULL, withoutPos(mcp.await(ctx, "drop", dropping)), "with more of it at the feet");
		expectCarried(ctx, server, "cobblestone 2304", "with more of it at the feet");
	}

	private static void keepsItInAHole(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		standIn(ctx, server, HOLE);
		carry(ctx, server, 0, List.of("cobblestone 64"));
		check("ERR NOT_ALLOWED | there is too little room around you: it would land at " + HOLE + "," + FEET + ",0, where you would pick it up again"
			+ " | hint=go to where there is more room, with goto or out of a hole with make_path, then call drop again", drop(ctx, mcp, arguments("cobblestone")), "in a hole");
		expectCarried(ctx, server, "cobblestone 64", "in a hole");
	}

	/** Vanilla: a rider picks up what lies around the horse, too. All of this cell does, which is wider than what a player on foot reaches. */
	private static void keepsItOnAHorse(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill -2 " + FEET + " -2 2 " + (FEET + 3) + " 2 glass");
		server.runCommand("fill -1 " + FEET + " -1 1 " + (FEET + 3) + " 1 air");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		server.runCommand("summon horse 0.5 " + FEET + " 0.5 {NoAI:1b,Tame:1b}");
		server.runCommand("ride @p mount @e[type=horse,limit=1]");
		ctx.waitFor(mc -> mc.player.isPassenger());
		carry(ctx, server, 0, List.of("cobblestone 64"));
		String reply = drop(ctx, mcp, arguments("cobblestone"));
		if (!reply.startsWith("ERR NOT_ALLOWED | there is too little room around you: ")) throw new AssertionError("drop on a horse in a cell: " + reply);
		expectCarried(ctx, server, "cobblestone 64", "on a horse in a cell");
		server.runCommand("ride @p dismount");
		server.runCommand("kill @e[type=horse]");
		BlockScene.clear(ctx, server);
	}

	private static void throwsIntoLava(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill -2 " + (Y - 1) + " 1 2 " + (Y - 1) + " 5 stone");
		server.runCommand("fill -1 " + Y + " 2 1 " + Y + " 4 lava");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("cobblestone 64"));
		JsonObject arguments = arguments("cobblestone");
		arguments.addProperty("x", 0);
		arguments.addProperty("y", Y);
		arguments.addProperty("z", 3);
		check("OK dropped=cobblestone n=64 pos=0," + Y + ",3 left=0 free=36", drop(ctx, mcp, arguments), "toward lava");
		ctx.waitTicks(UNTIL_PICKED_UP);
		int lying = lying(server, "cobblestone", new Vec3(0, Y, 0), 64);
		if (lying != 0) throw new AssertionError("toward lava: it should have burned, but " + lying + " are left");
		expectCarried(ctx, server, "", "toward lava");
		server.runCommand("fill -1 " + Y + " 2 1 " + Y + " 4 stone");
	}

	private static void dropsTheWorstTool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		standIn(ctx, server, TUNNEL);
		carry(ctx, server, 0, List.of("stone_pickaxe[damage=9]", "stone_pickaxe[damage=50]", "stone_pickaxe[enchantments={unbreaking:1},damage=90]"));
		check("OK dropped=stone_pickaxe n=1 left=2 free=34", withoutPos(drop(ctx, mcp, arguments("stone_pickaxe", 1))), "with several tools");
		List<Integer> damage = server.computeOnServer(s -> player(s).getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty())
			.map(stack -> stack.getDamageValue()).toList());
		if (!damage.equals(List.of(9, 90))) throw new AssertionError("drop should throw away the most worn plain pickaxe, but these are left: " + damage);

		carry(ctx, server, 0, List.of("enchanted_book[stored_enchantments={mending:1,unbreaking:3}]", "enchanted_book[stored_enchantments={unbreaking:1}]"));
		check("OK dropped=enchanted_book n=1 left=1 free=35", withoutPos(drop(ctx, mcp, arguments("enchanted_book", 1))), "with two books");
		int held = server.computeOnServer(s -> EnchantmentHelper.getEnchantmentsForCrafting(player(s).getMainHandItem()).size());
		if (held != 2) throw new AssertionError("drop should throw away the plainer book, and the one in hand should still hold 2 enchantments, not " + held);
	}

	private static void saysWhatCannotBeDropped(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt 3"));
		server.runCommand("item replace entity @a armor.head with iron_helmet");
		server.runCommand("item replace entity @a weapon.offhand with shield");
		ctx.waitFor(mc -> !mc.player.getOffhandItem().isEmpty());
		for (String item : List.of("iron_helmet", "shield")) {
			check("ERR NO_ITEM | you carry no " + item + " in the inventory | hint=call get_status to see what you carry", drop(ctx, mcp, arguments(item)),
				"with " + item + " on");
		}
		check("ERR NO_ITEM | you carry only 3 dirt | hint=leave out count to drop all of it", drop(ctx, mcp, arguments("dirt", 4)), "with too few");
		check("ERR INVALID_ARGUMENT | count must be at least 1", drop(ctx, mcp, arguments("dirt", 0)), "with none");
		check("ERR INVALID_ARGUMENT | there is no item dirty" + BlockScene.NO_SUCH_ITEM, drop(ctx, mcp, arguments("dirty")), "with a wrong item");
		JsonObject incomplete = arguments("dirt");
		incomplete.addProperty("x", 0);
		check("ERR INVALID_ARGUMENT | missing y", drop(ctx, mcp, incomplete), "with half a position");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot drop items in spectator mode | hint=ask the user to change that, then call it again", drop(ctx, mcp, arguments("dirt")),
			"in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		expectCarried(ctx, server, "dirt 3", "after nothing could be dropped");
	}

	/** That so many lie about where the reply says once the player could have picked them up. */
	private static void expectLying(ClientGameTestContext ctx, TestServerContext server, String item, int count, String reply, String when) {
		ctx.waitTicks(UNTIL_PICKED_UP);
		Matcher pos = POS.matcher(reply);
		if (!pos.find()) throw new AssertionError(when + ": no position in <" + reply + ">");
		Vec3 middle = Vec3.atCenterOf(new BlockPos(Integer.parseInt(pos.group(1)), Integer.parseInt(pos.group(2)), Integer.parseInt(pos.group(3))));
		int lying = lying(server, item, middle, NEAR);
		if (lying != count) throw new AssertionError(when + ": " + count + " " + item + " should lie near " + pos.group() + "but " + lying + " do; all: "
			+ server.computeOnServer(s -> player(s).level().getEntities(EntityTypes.ITEM, one -> true).stream().map(ItemEntity::position).toList()));
	}

	private static int lying(TestServerContext server, String item, Vec3 middle, double near) {
		return server.computeOnServer(s -> player(s).level().getEntities(EntityTypes.ITEM, new AABB(middle, middle).inflate(near),
			one -> BlockScene.isItem(one.getItem(), item)).stream().mapToInt(one -> one.getItem().getCount()).sum());
	}

	private static String withoutPos(String reply) {
		return POS.matcher(reply).replaceFirst(" ");
	}

	private static String drop(ClientGameTestContext ctx, McpTestClient mcp, JsonObject arguments) {
		return mcp.call(ctx, "drop", arguments);
	}

	private static JsonObject arguments(String item) {
		JsonObject o = new JsonObject();
		o.addProperty("item", item);
		return o;
	}

	private static JsonObject arguments(String item, int count) {
		JsonObject o = arguments(item);
		o.addProperty("count", count);
		return o;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("drop " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
