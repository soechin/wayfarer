package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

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
 * {@code mine} with a kind of block, on a rock high in the air: it digs a tunnel into a hill and goes on from its end in the next call; digs stairs down to one
 * where the ground is flat; lights it; keeps the floor of a cave; takes no block more than asked for by hand; takes all of a heap that is smaller, and says where more is; the grass
 * together with the dirt; what is in the floor, and leaves a way out; leaves what is beside water, lava or planks, and what lies there already; and refuses
 * what it does not gather.
 */
public class GatherGameTest implements FabricClientGameTest {
	private static final String NONE = "no place to dig it was found within 16 blocks, where what is beside water, lava or something that may be built has to stay";
	/** More than there is, or than a row has. */
	private static final int ALL = 64;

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
			digsATunnelAndGoesOnFromItsEnd(ctx, server, mcp);
			digsStairsDownIntoFlatGround(ctx, server, mcp);
			lightsTheTunnel(ctx, server, mcp);
			keepsTheFloorOfACave(ctx, server, mcp);
			takesNoBlockMoreThanAskedForByHand(ctx, server, mcp);
			takesAllOfAHeapThatFalls(ctx, server, mcp);
			fetchesWhatIsPushedAway(ctx, server, mcp);
			takesTheGrassWithTheDirt(ctx, server, mcp);
			leavesWhatIsBesideWaterLavaAndPlanks(ctx, server, mcp);
			leavesAWayOutOfTheFloor(ctx, server, mcp);
			tellsWhereMoreIs(ctx, server, mcp);
			refusesWhatItDoesNotGather(ctx, server, mcp);
		}
	}

	/** Before the second call the player is somewhere else, where they could begin another one sooner. */
	private static void digsATunnelAndGoesOnFromItsEnd(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos hill = new BlockPos(0, FEET, 3);
		fill(server, hill.west(SIDE), new BlockPos(SIDE, FEET + 4, SOUTH), "stone");
		start(ctx, server, 0, "iron_pickaxe");
		int stone = RockScene.count(server, Blocks.STONE);
		check("OK mined=stone n=27", mine(ctx, mcp, "stone", 20), "a hill", "cobblestone n=27");
		checkTunnel(server, hill, 3);
		teleport(ctx, server, -SIDE + 2, FEET, 1);
		check("OK mined=stone n=9", mine(ctx, mcp, "stone", 1), "a hill in a second call", "cobblestone n=9");
		checkTunnel(server, hill, 4);
		checkCount(server, Blocks.STONE, stone - 36, "stone, with nothing gone beside the tunnel");
		checkHas(server, "cobblestone", 36, "a hill");
		checkKeyboard(ctx, "after digging a tunnel");
	}

	/** That these rows, from the entrance to the south, are gone. */
	private static void checkTunnel(TestServerContext server, BlockPos entrance, int rows) {
		int left = server.computeOnServer(s -> (int) BlockPos.betweenClosedStream(entrance.west(), entrance.offset(1, 2, rows - 1))
			.filter(pos -> !s.overworld().getBlockState(pos).isAir()).count());
		if (left > 0) throw new AssertionError("a tunnel with " + rows + " rows should begin at " + text(entrance) + ", but " + left + " blocks of them are left");
	}

	/** The first call ends with the stairs, which bring enough, and the second one digs a row at their foot. Then {@code goto} takes the player up again. */
	private static void digsStairsDownIntoFlatGround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		start(ctx, server, 0, "iron_pickaxe");
		int stone = RockScene.count(server, Blocks.STONE);
		String first = mine(ctx, mcp, "stone", 1);
		int stairs = stone - RockScene.count(server, Blocks.STONE);
		check("OK mined=stone n=" + stairs, first, "flat ground", "cobblestone n=" + stairs);
		BlockPos foot = ctx.computeOnClient(mc -> mc.player.blockPosition());
		if (foot.getY() != FEET - 3) throw new AssertionError("three stairs should lead down to where a whole row is ahead, but the player is at " + text(foot));
		check("OK mined=stone n=9", mine(ctx, mcp, "stone", 9), "at the foot of the stairs", "cobblestone n=9");
		BlockPos above = new BlockPos(-5, FEET, -5);
		GotoDriver.check("OK pos=" + text(above), mcp.call(ctx, "goto", target(above)), "after digging into flat ground");
	}

	/** From a chamber in the middle of the rock, so that nothing that drops falls out at a side of it. */
	private static void lightsTheTunnel(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos chamber = new BlockPos(0, Y - 6, 0);
		fill(server, chamber, chamber.above(), "air");
		teleport(ctx, server, chamber.getX(), chamber.getY(), chamber.getZ());
		ctx.waitFor(mc -> mc.level.getBrightness(LightLayer.SKY, chamber) == 0 && mc.level.getBrightness(LightLayer.BLOCK, chamber) == 0);
		carry(ctx, server, 0, List.of("iron_pickaxe", "torch 5"));
		String answer = mine(ctx, mcp, "stone", 18);
		if (!answer.matches("OK mined=stone n=18 pos=\\S+ torches=1\ngot\n- cobblestone n=18")) throw new AssertionError("mine in the dark: " + answer);
		checkCount(server, Blocks.TORCH, 1, "torches in a short tunnel");
	}

	/** The walls are of planks, so that the only way is down. The tunnel goes below the floor, in which only the three stairs are missing. */
	private static void keepsTheFloorOfACave(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos north = new BlockPos(0, Y - 3, -SIDE + 2);
		BlockPos south = north.south(SIDE + 6);
		fill(server, north.offset(-2, 0, -1), south.offset(2, 2, 1), "oak_planks");
		fill(server, north.west(), south.offset(1, 1, 0), "air");
		start(ctx, server, north, "iron_pickaxe");
		int row = 9;
		String answer = mine(ctx, mcp, "stone", 2 * row);
		if (!answer.startsWith("OK mined=stone n=") || answer.contains(" stopped=")) throw new AssertionError("mine in a cave: " + answer);
		int holes = server.computeOnServer(s -> (int) BlockPos.betweenClosedStream(north.offset(-1, -1, 0), south.offset(1, -1, 0))
			.filter(pos -> !s.overworld().getBlockState(pos).is(Blocks.STONE)).count());
		if (holes != 3) throw new AssertionError("three stairs should lead through the floor of the cave, but " + holes + " blocks of it are gone");
		GotoDriver.check("OK pos=" + text(south), mcp.call(ctx, "goto", target(south)), "to the other end of the cave");
	}

	/** The second call finishes the row that the first one has begun. */
	private static void takesNoBlockMoreThanAskedForByHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos heap = new BlockPos(0, FEET, 3);
		fill(server, heap.west(), heap.offset(1, 2, 3), "dirt");
		start(ctx, server, 0, "wooden_pickaxe");
		checkByHand(4, mine(ctx, mcp, "dirt", 4), "dirt by hand");
		checkCount(server, Blocks.DIRT, 36 - 4, "dirt after taking four by hand");
		checkByHand(5, mine(ctx, mcp, "dirt", 5), "more dirt by hand");
		checkTunnel(server, heap, 1);
	}

	private static void checkByHand(int n, String answer, String when) {
		String slow = " slow=\"without wooden_shovel or better, each block takes longer, and mine stops as soon as it has count blocks\"";
		if (!answer.contains(slow + "\n")) throw new AssertionError("mine " + when + ": expected <" + slow + "> but was <" + answer + ">");
		check("OK mined=dirt n=" + n, answer.replace(slow, ""), when, "dirt n=" + n);
	}

	private static void takesAllOfAHeapThatFalls(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		fill(server, new BlockPos(-1, FEET, 3), new BlockPos(1, FEET + 2, 5), "sand");
		start(ctx, server, 0, "stone_shovel");
		server.runCommand("summon item " + (-SIDE + 0.5) + " " + FEET + " " + (-SIDE + 0.5) + " {Item:{id:\"minecraft:sand\",count:5}}");
		check("OK mined=sand n=27 stopped=none_near", mine(ctx, mcp, "sand", ALL), "a heap of sand", "sand n=27");
		checkCount(server, Blocks.SAND, 0, "sand after gathering it");
		checkHas(server, "sand", 27, "a heap of sand, without what lay there before");
	}

	/** What falls onto a drop can push it farther than any rolls by itself. */
	private static void fetchesWhatIsPushedAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos heap = new BlockPos(0, FEET, 3);
		fill(server, heap.west(), heap.offset(1, 2, 3), "dirt");
		start(ctx, server, 0, "wooden_pickaxe");
		var mining = mcp.send("mine", args("dirt", 2));
		ctx.waitFor(mc -> !mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(heap).inflate(3)).isEmpty());
		// The player looks for it in the next tick.
		ctx.waitTicks(2);
		server.runCommand("tp @e[type=item] 0.5 " + FEET + " " + (heap.getZ() - 8));
		checkByHand(2, mcp.await(ctx, "mine", mining), "dirt that is pushed away");
	}

	/** Two layers, wider than one tunnel. */
	private static void takesTheGrassWithTheDirt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		fill(server, new BlockPos(-2, FEET, 3), new BlockPos(2, FEET, 7), "dirt");
		fill(server, new BlockPos(-2, FEET + 1, 3), new BlockPos(2, FEET + 1, 7), "grass_block");
		start(ctx, server, 0, "iron_shovel");
		check("OK mined=dirt n=50 stopped=none_near", mine(ctx, mcp, "dirt", ALL), "dirt under grass", "dirt n=50");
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
		check("OK mined=dirt n=1 stopped=none_near", mine(ctx, mcp, "dirt", ALL), "beside water, lava and planks", "dirt n=1");
		expectOnServer(server, free, "air", "the dirt with nothing beside it");
		for (int i = 1; i < 4; i++) expectOnServer(server, free.east(2 * i), "dirt", "the dirt that has something beside it");
	}

	/** Two layers of gravel in the floor. The player leaves the stair on which they have come down. */
	private static void leavesAWayOutOfTheFloor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		fill(server, new BlockPos(-2, Y - 1, 2), new BlockPos(2, Y, 6), "gravel");
		// With one of stone it took about 780 ticks, and once in a while the 840 after which mine begins no further block.
		start(ctx, server, 0, "diamond_shovel");
		int stone = RockScene.count(server, Blocks.STONE);
		String answer = mine(ctx, mcp, "gravel", ALL);
		int gone = 50 - RockScene.count(server, Blocks.GRAVEL);
		if (gone < 40 || !answer.startsWith("OK mined=gravel n=" + gone + " stopped=none_near ")) throw new AssertionError("mine in the floor: " + gone + " are gone, and the reply was <" + answer + ">");
		checkCount(server, Blocks.STONE, stone, "the stone around the gravel");
		BlockPos out = new BlockPos(0, FEET, -3);
		GotoDriver.check("OK pos=" + text(out), mcp.call(ctx, "goto", target(out)), "after digging in the floor");
	}

	private static void tellsWhereMoreIs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos clay = new BlockPos(0, FEET, SOUTH - 1);
		placeAsGenerated(ctx, server, clay, "clay");
		start(ctx, server, -SIDE, "stone_shovel");
		BlockPos beside = clay.north();
		int away = beside.getZ() + SIDE;
		String expected = "ERR NOT_MINED | could not mine any clay: " + NONE + "; the nearest place to dig some is " + text(beside) + ", " + away
			+ " blocks away | hint=call goto with x=0 y=" + FEET + " z=" + beside.getZ() + ", then call mine again";
		String answer = mine(ctx, mcp, "clay", 1);
		if (!answer.equals(expected)) throw new AssertionError("mine far from it: expected <" + expected + "> but was <" + answer + ">");
		mcp.call(ctx, "goto", target(beside));
		check("OK mined=clay n=1", mine(ctx, mcp, "clay", 1), "where the error has led", "clay_ball n=4");
	}

	private static void refusesWhatItDoesNotGather(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		start(ctx, server, 0, "stone_shovel");
		checkStart("ERR NOT_ALLOWED | mine takes iron_ore as a whole vein or tree", mine(ctx, mcp, "iron_ore", 1));
		checkStart("ERR NOT_ALLOWED | without x, y and z, mine takes only what the ground and the rock", mine(ctx, mcp, "minecraft:cobblestone", 1));
		checkStart("ERR INVALID_ARGUMENT | there is no block stones", mine(ctx, mcp, "stones", 1));
		checkStart("ERR NO_ITEM | with what you carry, stone would break and drop nothing; you need a wooden_pickaxe", mine(ctx, mcp, "stone", 1));
		JsonObject both = target(BlockPos.ZERO);
		both.addProperty("block", "stone");
		checkStart("ERR INVALID_ARGUMENT | missing count", mcp.call(ctx, "mine", both));
		both.addProperty("count", 1);
		checkStart("ERR INVALID_ARGUMENT | block and x, y and z exclude each other", mcp.call(ctx, "mine", both));
		checkStart("ERR INVALID_ARGUMENT | count must be from 1 to 64", mine(ctx, mcp, "stone", 65));
	}

	private static void start(ClientGameTestContext ctx, TestServerContext server, int z, String tool) {
		start(ctx, server, new BlockPos(0, FEET, z), tool);
	}

	private static void start(ClientGameTestContext ctx, TestServerContext server, BlockPos place, String tool) {
		teleport(ctx, server, place.getX(), place.getY(), place.getZ());
		carry(ctx, server, 0, List.of(tool));
		ctx.waitFor(mc -> mc.level.getBlockState(place.below()).is(Blocks.STONE));
		// The client gets what a command fills a little later than the server.
		ctx.waitTicks(5);
	}

	private static String mine(ClientGameTestContext ctx, McpTestClient mcp, String block, int count) {
		return mcp.call(ctx, "mine", args(block, count));
	}

	private static JsonObject args(String block, int count) {
		JsonObject args = new JsonObject();
		args.addProperty("count", count);
		args.addProperty("block", block);
		return args;
	}

	/** Where the player ends depends on the way. */
	private static void check(String start, String answer, String when, String got) {
		String next = start.contains(" stopped=") ? " hint=\"call [^\n]+\"" : "";
		if (!answer.matches("(?s)" + start + " pos=\\S+" + next + "\ngot\n- " + got)) {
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
