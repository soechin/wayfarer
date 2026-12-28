package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.teleport;
import static wayfarer.gametest.RockScene.SIDE;
import static wayfarer.gametest.RockScene.SOUTH;
import static wayfarer.gametest.RockScene.checkCount;
import static wayfarer.gametest.RockScene.fill;
import static wayfarer.gametest.RockScene.rock;

/**
 * {@code mine} with only a kind of block, on a rock high in the air: it takes one stack of a hill and nothing of the floor; all of a heap that is smaller, and says where more is; the grass together with the dirt; what it gets at only once more is mined; leaves what is
 * beside water, lava or planks, and what lies there already; and refuses what it does not gather.
 */
public class GatherGameTest implements FabricClientGameTest {
	private static final String NONE = "none within 16 blocks is as high as your feet or higher, and free of water, lava and what may be built beside it";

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
			takesAStackOfAHillAndNothingOfTheFloor(ctx, server, mcp);
			fetchesWhatItGetsAtOnlyLater(ctx, server, mcp);
			takesAllOfAHeapThatFalls(ctx, server, mcp);
			takesTheGrassWithTheDirt(ctx, server, mcp);
			leavesWhatIsBesideWaterLavaAndPlanks(ctx, server, mcp);
			digsNoPits(ctx, server, mcp);
			tellsWhereMoreIs(ctx, server, mcp);
			refusesWhatItDoesNotGather(ctx, server, mcp);
		}
	}

	/** The hill is of the same stone as the floor on which it and the player stand. */
	private static void takesAStackOfAHillAndNothingOfTheFloor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int floor = RockScene.count(server, Blocks.STONE);
		fill(server, new BlockPos(-2, FEET, 3), new BlockPos(2, FEET + 3, 7), "stone");
		// Measured: with one of iron, the time is up after 59.
		start(ctx, server, 0, "diamond_pickaxe");
		check("OK mined=stone n=64", mine(ctx, mcp, "stone"), "a hill", "cobblestone n=64");
		checkCount(server, Blocks.STONE, floor + 100 - 64, "stone of the hill and the floor");
		if (server.computeOnServer(s -> BlockPos.betweenClosedStream(-SIDE, Y, -SIDE, SIDE, Y, SOUTH).anyMatch(pos -> !s.overworld().getBlockState(pos).is(Blocks.STONE)))) {
			throw new AssertionError("there is a hole in the floor");
		}
		checkHas(server, "cobblestone", 64, "a hill");
		checkKeyboard(ctx, "after gathering stone");
	}

	/**
	 * The player digs the first block through a window, so that what it drops lies in a closed passage. The other two shut its far end, out of reach from
	 * there and too far away for the drop to roll to them.
	 */
	private static void fetchesWhatItGetsAtOnlyLater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int window = -3;
		int end = 9;
		fill(server, new BlockPos(-1, FEET, window), new BlockPos(1, FEET + 2, end), "dirt");
		fill(server, new BlockPos(0, FEET, window + 1), new BlockPos(0, FEET + 1, end - 1), "air");
		fill(server, new BlockPos(0, FEET + 1, window), new BlockPos(0, FEET + 1, window), "air");
		fill(server, new BlockPos(0, FEET, window + 1), new BlockPos(0, FEET, window + 1), "stone");
		fill(server, new BlockPos(0, FEET, end), new BlockPos(0, FEET + 1, end), "stone");
		start(ctx, server, window - 1, "diamond_pickaxe");
		check("OK mined=stone n=3 stopped=none_near", mine(ctx, mcp, "stone"), "a passage behind a window", "cobblestone n=3");
	}

	private static void takesAllOfAHeapThatFalls(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		fill(server, new BlockPos(-1, FEET, 3), new BlockPos(1, FEET + 2, 5), "sand");
		start(ctx, server, 0, "stone_shovel");
		server.runCommand("summon item " + (-SIDE + 0.5) + " " + FEET + " " + (-SIDE + 0.5) + " {Item:{id:\"minecraft:sand\",count:5}}");
		check("OK mined=sand n=27 stopped=none_near", mine(ctx, mcp, "sand"), "a heap of sand", "sand n=27");
		checkCount(server, Blocks.SAND, 0, "sand after gathering it");
		checkHas(server, "sand", 27, "a heap of sand, without what lay there before");
	}

	/** Under grass that stays, the dirt that drops would lie where the player does not fit in. */
	private static void takesTheGrassWithTheDirt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		fill(server, new BlockPos(-2, FEET, 3), new BlockPos(2, FEET, 7), "dirt");
		fill(server, new BlockPos(-2, FEET + 1, 3), new BlockPos(2, FEET + 1, 7), "grass_block");
		start(ctx, server, 0, "iron_shovel");
		check("OK mined=dirt n=50 stopped=none_near", mine(ctx, mcp, "dirt"), "dirt under grass", "dirt n=50");
	}

	/** Four blocks of dirt that show on several sides, of which only the first one has nothing beside it. */
	private static void leavesWhatIsBesideWaterLavaAndPlanks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos free = new BlockPos(-4, FEET, 3);
		for (int i = 0; i < 4; i++) placeAsGenerated(ctx, server, free.east(2 * i), "dirt");
		placeAsGenerated(ctx, server, free.east(2).below(), "water");
		placeAsGenerated(ctx, server, free.east(4).below(), "lava");
		placeAsGenerated(ctx, server, free.east(6).south(), "oak_planks");
		start(ctx, server, 0, "stone_shovel");
		check("OK mined=dirt n=1 stopped=none_near", mine(ctx, mcp, "dirt"), "beside water, lava and planks", "dirt n=1");
		expectOnServer(server, free, "air", "the dirt with nothing beside it");
		for (int i = 1; i < 4; i++) expectOnServer(server, free.east(2 * i), "dirt", "the dirt that has something beside it");
	}

	private static void digsNoPits(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		fill(server, new BlockPos(-2, Y - 1, 2), new BlockPos(2, Y, 6), "gravel");
		start(ctx, server, 0, "stone_shovel");
		String answer = mine(ctx, mcp, "gravel");
		String expected = "ERR NOT_MINED | could not mine any gravel: " + NONE + ", and no way leads to any farther away | hint=call find_blocks to see where there is some;"
			+ " what lies lower than your feet takes break_block, or level_ground for an area";
		if (!answer.equals(expected)) throw new AssertionError("mine in the floor: expected <" + expected + "> but was <" + answer + ">");
		checkCount(server, Blocks.GRAVEL, 50, "gravel in the floor");
	}

	private static void tellsWhereMoreIs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos clay = new BlockPos(0, FEET, SOUTH - 1);
		placeAsGenerated(ctx, server, clay, "clay");
		start(ctx, server, -SIDE, "stone_shovel");
		BlockPos beside = clay.north();
		int away = beside.getZ() + SIDE;
		String expected = "ERR NOT_MINED | could not mine any clay: " + NONE + "; the nearest place beside some is " + text(beside) + ", " + away
			+ " blocks away | hint=call goto with x=0 y=" + FEET + " z=" + beside.getZ() + ", then call mine again";
		String answer = mine(ctx, mcp, "clay");
		if (!answer.equals(expected)) throw new AssertionError("mine far from it: expected <" + expected + "> but was <" + answer + ">");
		mcp.call(ctx, "goto", target(beside));
		check("OK mined=clay n=1 stopped=none_near", mine(ctx, mcp, "clay"), "where the error has led", "clay_ball n=4");
	}

	private static void refusesWhatItDoesNotGather(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		start(ctx, server, 0, "stone_shovel");
		checkStart("ERR NOT_ALLOWED | mine takes iron_ore as a whole vein or tree", mine(ctx, mcp, "iron_ore"));
		checkStart("ERR NOT_ALLOWED | without x, y and z, mine takes only what the ground and the rock", mine(ctx, mcp, "minecraft:cobblestone"));
		checkStart("ERR INVALID_ARGUMENT | there is no block stones", mine(ctx, mcp, "stones"));
		checkStart("ERR NO_ITEM | with what you carry, stone would break and drop nothing; you need a wooden_pickaxe", mine(ctx, mcp, "stone"));
		JsonObject both = target(BlockPos.ZERO);
		both.addProperty("block", "stone");
		checkStart("ERR INVALID_ARGUMENT | block and x, y and z exclude each other", mcp.call(ctx, "mine", both));
	}

	private static void start(ClientGameTestContext ctx, TestServerContext server, int z, String tool) {
		teleport(ctx, server, 0, FEET, z);
		carry(ctx, server, 0, List.of(tool));
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, Y, z)).is(Blocks.STONE));
		// The client gets what a command fills a little later than the server.
		ctx.waitTicks(5);
	}

	private static String mine(ClientGameTestContext ctx, McpTestClient mcp, String block) {
		JsonObject args = new JsonObject();
		args.addProperty("block", block);
		return mcp.call(ctx, "mine", args);
	}

	/** Where the player ends depends on the way. */
	private static void check(String start, String answer, String when, String got) {
		if (!answer.matches("(?s)" + start + " pos=\\S+\ngot\n- " + got)) {
			throw new AssertionError("mine " + when + ": expected <" + start + " pos=...> and got " + got + ", with nothing left lying, but was <" + answer + ">");
		}
	}

	private static void checkStart(String start, String answer) {
		if (!answer.startsWith(start)) throw new AssertionError("mine: expected <" + start + "...> but was <" + answer + ">");
	}

	private static void checkHas(TestServerContext server, String item, int expected, String when) {
		int has = server.computeOnServer(s -> count(BlockScene.player(s), item));
		if (has != expected) throw new AssertionError(when + ": the player should have " + expected + " " + item + " but has " + has);
	}
}
