package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.FRONT_TEXT;
import static wayfarer.gametest.BlockScene.START;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.RockScene.SIDE;
import static wayfarer.gametest.RockScene.SOUTH;
import static wayfarer.gametest.RockScene.fill;
import static wayfarer.gametest.RockScene.rock;

/**
 * {@code break_block} and {@code mine} dig with the tool that the AI chooses by its kind, its enchantments or both, although the player would take another one.
 * {@code mine} digs what is in the way with it as well if that spares a better one, and with another one if that spares it. What they do not carry, and what gets nothing out of the block, they refuse, and a vein ends when the tool does.
 */
public class ChosenToolGameTest implements FabricClientGameTest {
	private static final String SILK_TOUCH = "iron_pickaxe[enchantments={silk_touch:1}]";
	/** The nearest blocks of a hill in front of the player. */
	private static final BlockPos HILL = new BlockPos(0, FEET, 3);
	private static final BlockPos ORE = HILL.offset(0, 1, 1);
	private static final String CARRIED = "; the tools you carry are stone_pickaxe uses=131; iron_axe uses=250; diamond_pickaxe uses=1561 enchantments=silk_touch:1"
		+ " | hint=give tool and enchantment of one of these that is good enough, or get one first";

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
			breaksWithTheChosenOne(ctx, server, mcp);
			getsTheBlockItself(ctx, server, mcp);
			refusesWhatWillNotDo(ctx, server, mcp);
			minesOnlyTheOreWithIt(ctx, server, mcp);
			sparesTheBetterOne(ctx, server, mcp);
			stopsWhenItIsGone(ctx, server, mcp);
			keepsItFromBreaking(ctx, server, mcp);
			digsStairsAndTunnelsWithIt(ctx, server, mcp);
			keepsItFromBreakingOnTheStairs(ctx, server, mcp);
			hasRoomForTheBlockItself(ctx, server, mcp);
			gathersWhatDropsOnlyWithSilkTouch(ctx, server, mcp);
		}
	}

	/** Three diamond pickaxes that differ only in their enchantments, and a book with one of these. */
	private static void breaksWithTheChosenOne(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("enchanted_book[stored_enchantments={fortune:3}]", "iron_pickaxe", "diamond_pickaxe[enchantments={fortune:3}]", "diamond_pickaxe",
			"diamond_pickaxe[enchantments={silk_touch:1}]"));
		takes(ctx, server, mcp, null, null, 1);
		takes(ctx, server, mcp, "diamond_pickaxe", null, 3);
		takes(ctx, server, mcp, "minecraft:diamond_pickaxe", "fortune", 2);
		takes(ctx, server, mcp, null, "silk_touch", 4);
		takes(ctx, server, mcp, null, "fortune:3", 2);
	}

	private static void takes(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool, String enchantment, int expected) {
		place(ctx, server, FRONT, "diamond_ore");
		String when = "with tool=" + tool + " enchantment=" + enchantment;
		String answer = breakBlock(ctx, mcp, tool, enchantment);
		String drop = "silk_touch".equals(enchantment) ? "diamond_ore" : "diamond";
		if (!answer.matches("OK broke=diamond_ore pos=" + FRONT_TEXT + "\ngot\n- " + drop + " n=\\d")) throw new AssertionError(when + ": " + answer);
		int slot = ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
		if (slot != expected) throw new AssertionError(when + ": slot " + expected + " should be in hand, not " + slot);
	}

	/** By hand, glass drops nothing and ice becomes water. */
	private static void getsTheBlockItself(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("iron_pickaxe", SILK_TOUCH));
		for (String block : List.of("glass", "ice")) {
			place(ctx, server, FRONT, block);
			check("OK broke=" + block + " pos=" + FRONT_TEXT + "\ngot\n- " + block + " n=1", breakBlock(ctx, mcp, null, "silk_touch"), "for " + block);
			expectOnServer(server, FRONT, "air", "where the " + block + " was");
		}
	}

	private static void refusesWhatWillNotDo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_pickaxe", "iron_axe", "diamond_pickaxe[enchantments={silk_touch:1}]", "stick"));
		place(ctx, server, FRONT, "diamond_ore");
		check("ERR NO_ITEM | you carry no diamond_pickaxe with fortune" + CARRIED, breakBlock(ctx, mcp, "diamond_pickaxe", "fortune"), "with what is not carried");
		check("ERR NO_ITEM | with your stone_pickaxe, diamond_ore would break and drop nothing; it takes iron_pickaxe or better" + CARRIED,
			breakBlock(ctx, mcp, "stone_pickaxe", null), "with a tool that is not good enough");
		check("ERR INVALID_ARGUMENT | stick is no tool | hint=write the id of a pickaxe, axe, shovel, hoe, sword or shears, such as diamond_pickaxe, or leave tool out for the best one",
			breakBlock(ctx, mcp, "stick", null), "with a stick");
		check("ERR INVALID_ARGUMENT | there is no item pickaxe" + BlockScene.NO_SUCH_ITEM, breakBlock(ctx, mcp, "pickaxe", null), "with an id that does not exist");
		check("ERR NO_ITEM | with your iron_axe, diamond_ore would break and drop nothing; it takes iron_pickaxe or better" + CARRIED,
			mine(ctx, mcp, FRONT, 1, "iron_axe", null), "for mine");
		expectOnServer(server, FRONT, "diamond_ore", "after refusing every tool");
		place(ctx, server, FRONT, "air");
	}

	/** Two blocks of ore behind stone. */
	private static void minesOnlyTheOreWithIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		hill(ctx, server, "stone");
		place(ctx, server, ORE, "iron_ore");
		place(ctx, server, ORE.east(), "iron_ore");
		carry(ctx, server, 0, List.of("iron_pickaxe", SILK_TOUCH));
		String answer = mine(ctx, mcp, ORE, 2, null, "silk_touch");
		if (!answer.startsWith("OK mined=iron_ore n=2 pos=") || !answer.contains("\n- iron_ore n=2")) throw new AssertionError("mine with silk touch: " + answer);
		if (used(server, 1) != 2) throw new AssertionError("the pickaxe with silk touch should have dug the two blocks of ore and nothing else, but has " + used(server, 1) + " uses less");
	}

	/** Iron ore behind stone, and a stone pickaxe that is good enough for both. */
	private static void sparesTheBetterOne(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		hill(ctx, server, "stone");
		place(ctx, server, ORE, "iron_ore");
		carry(ctx, server, 0, List.of("iron_pickaxe", "stone_pickaxe"));
		String answer = mine(ctx, mcp, ORE, 1, "stone_pickaxe", null);
		if (!answer.startsWith("OK mined=iron_ore n=1 pos=")) throw new AssertionError("mine with a stone pickaxe: " + answer);
		if (used(server, 0) != 0 || used(server, 1) < 2) throw new AssertionError("the stone pickaxe should have dug all of it, but the uses are " + used(server, 1) + ", and " + used(server, 0) + " of the iron one");
	}

	/** How many uses less the tool in that slot has than a new one. */
	private static int used(TestServerContext server, int slot) {
		return server.computeOnServer(s -> BlockScene.player(s).getInventory().getItem(slot).getDamageValue());
	}

	/** Vanilla: a stone pickaxe lasts for 131 blocks. */
	private static void stopsWhenItIsGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		hill(ctx, server, "stone");
		for (int x = -1; x <= 1; x++) place(ctx, server, HILL.offset(x, 1, 0), "iron_ore");
		carry(ctx, server, 0, List.of("iron_pickaxe", "stone_pickaxe[damage=129]"));
		String answer = mine(ctx, mcp, HILL.above(), 3, "stone_pickaxe", null);
		if (!answer.startsWith("OK mined=iron_ore n=2 left=1 stopped=no_tool ")) throw new AssertionError("with a chosen pickaxe for two blocks: " + answer);
	}

	/** Vanilla: a diamond pickaxe lasts for 1561 blocks. */
	private static void keepsItFromBreaking(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		hill(ctx, server, "stone");
		place(ctx, server, HILL.above(), "iron_ore");
		carry(ctx, server, 0, List.of("iron_pickaxe", "diamond_pickaxe[damage=1551]"));
		check("ERR NO_ITEM | the only tool of those you have chosen with which iron_ore drops anything is about to break, and one that is enchanted or made of diamond or"
			+ " netherite keeps its last 10 uses for a repair | hint=repair it with anvil, or choose another one, then call mine again",
			mine(ctx, mcp, HILL.above(), 1, "diamond_pickaxe", null), "with a worn diamond pickaxe");
	}

	/** The stairs down count as well, so they are dug with the same tool as the row at their foot. */
	private static void digsStairsAndTunnelsWithIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		start(ctx, server);
		carry(ctx, server, 0, List.of("iron_pickaxe", SILK_TOUCH));
		for (String where : List.of("stairs", "a tunnel")) {
			int stone = RockScene.count(server, Blocks.STONE);
			String answer = gather(ctx, mcp, "stone", 1, "silk_touch");
			int gone = stone - RockScene.count(server, Blocks.STONE);
			if (!answer.matches("OK mined=stone n=" + gone + " pos=\\S+\ngot\n- stone n=" + gone)) throw new AssertionError("digging " + where + " with silk touch: " + answer);
		}
	}

	/** With two uses more than it keeps, and another pickaxe that could dig the rest. */
	private static void keepsItFromBreakingOnTheStairs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		start(ctx, server);
		carry(ctx, server, 0, List.of("iron_pickaxe", "diamond_pickaxe[damage=1549]"));
		JsonObject args = new JsonObject();
		args.addProperty("block", "stone");
		args.addProperty("count", 9);
		String answer = call(ctx, mcp, "mine", args, "diamond_pickaxe", null);
		if (!answer.startsWith("OK mined=stone n=2 stopped=tool_wears_out ")) throw new AssertionError("with a worn diamond pickaxe on the stairs: " + answer);
	}

	/** Without silk touch there is no room for the cobblestone from it. */
	private static void hasRoomForTheBlockItself(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		hill(ctx, server, "stone");
		List<String> items = new ArrayList<>(List.of(SILK_TOUCH, "stone 60"));
		items.addAll(Collections.nCopies(34, "stick 64"));
		carry(ctx, server, 0, items);
		String answer = gather(ctx, mcp, "stone", 9, "silk_touch");
		if (!answer.startsWith("OK mined=stone n=4 stopped=inventory_full ") || !answer.contains("\ngot\n- stone n=4")) throw new AssertionError("with room for four: " + answer);
	}

	private static void gathersWhatDropsOnlyWithSilkTouch(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		hill(ctx, server, "packed_ice");
		carry(ctx, server, 0, List.of("iron_pickaxe", SILK_TOUCH));
		check("ERR NOT_ALLOWED | packed_ice drops nothing without silk touch | hint=when you carry a tool with silk_touch, call mine with block=packed_ice and"
			+ " enchantment=silk_touch", gather(ctx, mcp, "packed_ice", 9, null), "for ice without silk touch");
		String answer = gather(ctx, mcp, "packed_ice", 9, "silk_touch");
		if (!answer.matches("OK mined=packed_ice n=9 pos=\\S+\ngot\n- packed_ice n=9")) throw new AssertionError("ice with silk touch: " + answer);
	}

	/** The rock with a hill on it in front of the player, with a flat side toward them. */
	private static void hill(ClientGameTestContext ctx, TestServerContext server, String block) {
		rock(server);
		fill(server, HILL.west(SIDE), new BlockPos(SIDE, FEET + 4, SOUTH), block);
		start(ctx, server);
	}

	private static void start(ClientGameTestContext ctx, TestServerContext server) {
		GotoDriver.teleport(ctx, server, START.getX(), START.getY(), START.getZ());
		// The client gets what a command fills a little later than the server.
		ctx.waitTicks(5);
	}

	private static String breakBlock(ClientGameTestContext ctx, McpTestClient mcp, String tool, String enchantment) {
		return call(ctx, mcp, "break_block", target(FRONT), tool, enchantment);
	}

	private static String mine(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos, int count, String tool, String enchantment) {
		JsonObject args = target(pos);
		args.addProperty("count", count);
		return call(ctx, mcp, "mine", args, tool, enchantment);
	}

	private static String gather(ClientGameTestContext ctx, McpTestClient mcp, String block, int count, String enchantment) {
		JsonObject args = new JsonObject();
		args.addProperty("block", block);
		args.addProperty("count", count);
		return call(ctx, mcp, "mine", args, null, enchantment);
	}

	private static String call(ClientGameTestContext ctx, McpTestClient mcp, String name, JsonObject args, String tool, String enchantment) {
		if (tool != null) args.addProperty("tool", tool);
		if (enchantment != null) args.addProperty("enchantment", enchantment);
		return mcp.call(ctx, name, args);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError(when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
